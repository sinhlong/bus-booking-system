package com.busbooking.bus_booking_api.service;

import com.busbooking.bus_booking_api.entity.Booking;
import com.busbooking.bus_booking_api.entity.Payment;
import com.busbooking.bus_booking_api.entity.Ticket;
import com.busbooking.bus_booking_api.repository.BookingRepository;
import com.busbooking.bus_booking_api.repository.PaymentRepository;
import com.busbooking.bus_booking_api.repository.TicketRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;

import static com.busbooking.bus_booking_api.exception.ApiErrors.*;

/**
 * DFD 5.0 Process Payment -> 6.0 Confirm Booking -> 7.0 Generate Ticket.
 * One payment per booking. To pay the rest of a partial payment, edit the payment.
 */
@Service
public class PaymentService {

    private static final Set<String> METHODS =
            Set.of("Cash", "ABA", "Wing", "Card", "Bank Transfer", "Online Payment");

    private final PaymentRepository paymentRepository;
    private final BookingRepository bookingRepository;
    private final TicketRepository ticketRepository;

    public PaymentService(
            PaymentRepository paymentRepository,
            BookingRepository bookingRepository,
            TicketRepository ticketRepository
    ) {
        this.paymentRepository = paymentRepository;
        this.bookingRepository = bookingRepository;
        this.ticketRepository = ticketRepository;
    }

    public List<Payment> getAllPayment() {
        return paymentRepository.findAll();
    }

    public Payment getPaymentById(Integer id) {
        return paymentRepository.findById(id)
                .orElseThrow(() -> notFound("Payment #" + id + " not found"));
    }

    private void processPayment(Payment payment) {
        require(payment.getBooking() != null && payment.getBooking().getBookingId() != null,
                "Booking is required");
        require(!isBlank(payment.getPaymentMethod()) && METHODS.contains(payment.getPaymentMethod()),
                "Please choose a valid payment method");

        Booking booking = bookingRepository.findById(payment.getBooking().getBookingId())
                .orElseThrow(() -> notFound("Booking not found"));

        if (BookingService.CANCELLED.equalsIgnoreCase(booking.getBookingStatus())) {
            throw badRequest("This booking is cancelled and cannot be paid");
        }
        require(booking.getSchedule() != null && booking.getSchedule().getPrice() != null,
                "Booking does not have a schedule");

        double totalAmount = booking.getSchedule().getPrice();
        double paidAmount = payment.getPaymentPaidAmount();

        require(totalAmount > 0, "Invalid ticket price");
        require(paidAmount >= 0, "Paid amount cannot be negative");
        require(paidAmount <= totalAmount, "Paid amount cannot be greater than total amount");

        payment.setBooking(booking);
        payment.setPaymentTotalAmount(totalAmount);

        if (paidAmount == 0) {
            payment.setPaymentStatus("Unpaid");
        } else if (paidAmount < totalAmount) {
            payment.setPaymentStatus("Partial");
        } else {
            payment.setPaymentStatus("Paid");
        }
    }

    @Transactional
    public Payment createPayment(Payment payment) {
        payment.setPaymentId(null);   // the database makes the ID
        Integer bookingId = payment.getBooking() == null ? null : payment.getBooking().getBookingId();
        if (bookingId != null && paymentRepository.existsByBooking_BookingId(bookingId)) {
            throw conflict("Booking #" + bookingId + " already has a payment. Edit that payment to add more money.");
        }
        processPayment(payment);
        Payment savedPayment = paymentRepository.save(payment);
        syncBookingAndTicket(savedPayment);
        return savedPayment;
    }

    @Transactional
    public Payment updatePayment(Integer id, Payment payment) {
        Payment existingPayment = getPaymentById(id);

        Integer newBookingId = payment.getBooking() == null ? null : payment.getBooking().getBookingId();
        Integer oldBookingId = existingPayment.getBooking().getBookingId();
        if (newBookingId != null && !newBookingId.equals(oldBookingId)) {
            throw badRequest("A payment cannot be moved to another booking");
        }

        existingPayment.setPaymentMethod(payment.getPaymentMethod());
        existingPayment.setPaymentPaidAmount(payment.getPaymentPaidAmount());
        processPayment(existingPayment);

        Payment savedPayment = paymentRepository.save(existingPayment);
        syncBookingAndTicket(savedPayment);
        return savedPayment;
    }

    /** Paid -> booking Confirmed + ticket. Not fully paid -> booking Pending, no ticket. */
    private void syncBookingAndTicket(Payment payment) {
        Booking booking = payment.getBooking();

        if ("Paid".equalsIgnoreCase(payment.getPaymentStatus())) {
            booking.setBookingStatus(BookingService.CONFIRMED);
            bookingRepository.save(booking);
            createTicketIfNeeded(booking);
        } else {
            booking.setBookingStatus(BookingService.PENDING);
            bookingRepository.save(booking);
            ticketRepository.findByBooking_BookingId(booking.getBookingId())
                    .ifPresent(ticketRepository::delete);
        }
    }

    private void createTicketIfNeeded(Booking booking) {
        if (ticketRepository.findByBooking_BookingId(booking.getBookingId()).isPresent()) {
            return;
        }
        Ticket ticket = new Ticket();
        ticket.setBooking(booking);
        ticket.setTicketNumber("TKT-" + booking.getBookingId());
        ticket.setTicketQrCode("TICKET-" + booking.getBookingId());
        ticketRepository.save(ticket);
    }

    /** Deleting a payment undoes it: booking back to Pending, ticket removed. */
    @Transactional
    public boolean deletePaymentById(Integer id) {
        Payment payment = getPaymentById(id);
        Booking booking = payment.getBooking();

        ticketRepository.findByBooking_BookingId(booking.getBookingId())
                .ifPresent(ticketRepository::delete);
        paymentRepository.delete(payment);

        if (!BookingService.CANCELLED.equalsIgnoreCase(booking.getBookingStatus())) {
            booking.setBookingStatus(BookingService.PENDING);
            bookingRepository.save(booking);
        }
        return true;
    }
}
