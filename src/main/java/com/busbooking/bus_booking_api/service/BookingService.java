package com.busbooking.bus_booking_api.service;

import com.busbooking.bus_booking_api.entity.Booking;
import com.busbooking.bus_booking_api.entity.Customer;
import com.busbooking.bus_booking_api.entity.Payment;
import com.busbooking.bus_booking_api.entity.Schedule;
import com.busbooking.bus_booking_api.repository.BookingRepository;
import com.busbooking.bus_booking_api.repository.CustomerRepository;
import com.busbooking.bus_booking_api.repository.PaymentRepository;
import com.busbooking.bus_booking_api.repository.ScheduleRepository;
import com.busbooking.bus_booking_api.repository.TicketRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

import static com.busbooking.bus_booking_api.exception.ApiErrors.*;

@Service
public class BookingService {

    public static final String PENDING = "Pending";
    public static final String CONFIRMED = "Confirmed";
    public static final String CANCELLED = "Cancelled";
    private static final Set<String> STATUSES = Set.of(PENDING, CONFIRMED, CANCELLED);

    private final BookingRepository bookingRepository;
    private final CustomerRepository customerRepository;
    private final ScheduleRepository scheduleRepository;
    private final PaymentRepository paymentRepository;
    private final TicketRepository ticketRepository;

    public BookingService(BookingRepository bookingRepository,
                          CustomerRepository customerRepository,
                          ScheduleRepository scheduleRepository,
                          PaymentRepository paymentRepository,
                          TicketRepository ticketRepository) {
        this.bookingRepository = bookingRepository;
        this.customerRepository = customerRepository;
        this.scheduleRepository = scheduleRepository;
        this.paymentRepository = paymentRepository;
        this.ticketRepository = ticketRepository;
    }

    public List<Booking> getAllBooking(){
        return bookingRepository.findAll();
    }

    public Booking getBookingById(Integer id){
        return bookingRepository.findById(id)
                .orElseThrow(() -> notFound("Booking #" + id + " not found"));
    }

    /** Loads the real customer and schedule, so we never trust only the IDs sent by the browser. */
    private void setBookingRelations(Booking booking){
        require(booking.getCustomer() != null && booking.getCustomer().getCustomerId() != null,
                "Please select a customer");
        require(booking.getSchedule() != null && booking.getSchedule().getScheduleId() != null,
                "Please select a scheduled trip");

        Customer customer = customerRepository.findById(booking.getCustomer().getCustomerId())
                .orElseThrow(() -> notFound("Customer not found"));
        Schedule schedule = scheduleRepository.findById(booking.getSchedule().getScheduleId())
                .orElseThrow(() -> notFound("Scheduled trip not found"));

        booking.setCustomer(customer);
        booking.setSchedule(schedule);
    }

    /** DFD 3.0 Check Seat Availability: seat must be 1..bus total seats and not taken. */
    private void checkSeat(Booking booking, Integer ignoreBookingId){
        String seat = booking.getBookingSeatNo() == null ? "" : booking.getBookingSeatNo().trim();
        require(!seat.isEmpty(), "Please select a seat");

        int seatNo;
        try {
            seatNo = Integer.parseInt(seat);
        } catch (NumberFormatException e) {
            throw badRequest("Seat number must be a number");
        }

        Integer totalSeats = booking.getSchedule().getBus() == null
                ? null : booking.getSchedule().getBus().getBusTotalSeat();
        require(totalSeats != null && totalSeats > 0, "This trip has no bus with seats");
        require(seatNo >= 1 && seatNo <= totalSeats,
                "Seat must be between 1 and " + totalSeats + " for this bus");

        booking.setBookingSeatNo(String.valueOf(seatNo));

        boolean taken = ignoreBookingId == null
                ? bookingRepository.existsBySchedule_ScheduleIdAndBookingSeatNoAndBookingStatusNot(
                        booking.getSchedule().getScheduleId(), booking.getBookingSeatNo(), CANCELLED)
                : bookingRepository.existsBySchedule_ScheduleIdAndBookingSeatNoAndBookingStatusNotAndBookingIdNot(
                        booking.getSchedule().getScheduleId(), booking.getBookingSeatNo(), CANCELLED, ignoreBookingId);
        if (taken) {
            throw conflict("Seat " + seatNo + " is already booked on this trip");
        }
    }

    private void checkTripNotDeparted(Schedule schedule){
        if (schedule.getDepartDate() == null || schedule.getDepartTime() == null) {
            return;
        }
        LocalDateTime departure = LocalDateTime.of(schedule.getDepartDate(), schedule.getDepartTime());
        if (departure.isBefore(LocalDateTime.now())) {
            throw badRequest("This trip has already departed and can no longer be booked");
        }
    }

    @Transactional
    public Booking createBooking(Booking booking){
        booking.setBookingId(null);          // the database makes the ID
        setBookingRelations(booking);
        checkTripNotDeparted(booking.getSchedule());
        checkSeat(booking, null);
        booking.setBookingStatus(PENDING);   // only a full payment can confirm it
        return bookingRepository.save(booking);
    }

    @Transactional
    public Booking updateBooking(Integer id , Booking booking){
        Booking existingBooking = getBookingById(id);
        setBookingRelations(booking);

        String newStatus = booking.getBookingStatus() == null
                ? existingBooking.getBookingStatus() : booking.getBookingStatus().trim();
        require(STATUSES.contains(newStatus), "Status must be Pending, Confirmed or Cancelled");

        boolean tripOrSeatChanged =
                !existingBooking.getSchedule().getScheduleId().equals(booking.getSchedule().getScheduleId())
                || !String.valueOf(existingBooking.getBookingSeatNo()).equals(String.valueOf(booking.getBookingSeatNo()).trim());

        if (tripOrSeatChanged) {
            checkTripNotDeparted(booking.getSchedule());
        }
        if (!CANCELLED.equals(newStatus)) {
            checkSeat(booking, id);
        }

        // A booking can only be "Confirmed" when it is fully paid (DFD 5.0 -> 6.0).
        Payment payment = paymentRepository.findByBooking_BookingId(id).orElse(null);
        boolean fullyPaid = payment != null && "Paid".equalsIgnoreCase(payment.getPaymentStatus());
        if (CONFIRMED.equals(newStatus) && !fullyPaid) {
            throw badRequest("A booking is confirmed automatically after full payment");
        }
        if (PENDING.equals(newStatus) && fullyPaid) {
            newStatus = CONFIRMED;
        }

        existingBooking.setSchedule(booking.getSchedule());
        existingBooking.setCustomer(booking.getCustomer());
        existingBooking.setBookingSeatNo(booking.getBookingSeatNo());
        existingBooking.setBookingStatus(newStatus);

        // A cancelled booking has no valid ticket any more.
        if (CANCELLED.equals(newStatus)) {
            ticketRepository.findByBooking_BookingId(id).ifPresent(ticketRepository::delete);
        }

        return bookingRepository.save(existingBooking);
    }

    @Transactional
    public boolean deleteById(Integer id){
        Booking booking = getBookingById(id);
        if (paymentRepository.existsByBooking_BookingId(id)) {
            throw conflict("Booking #" + id + " has a payment. Delete the payment first, or set the booking to Cancelled.");
        }
        ticketRepository.findByBooking_BookingId(id).ifPresent(ticketRepository::delete);
        bookingRepository.delete(booking);
        return true;
    }
}
