package com.busbooking.bus_booking_api.service;

import com.busbooking.bus_booking_api.entity.Booking;
import com.busbooking.bus_booking_api.entity.Ticket;
import com.busbooking.bus_booking_api.repository.BookingRepository;
import com.busbooking.bus_booking_api.repository.TicketRepository;
import org.springframework.stereotype.Service;

import java.util.List;

import static com.busbooking.bus_booking_api.exception.ApiErrors.*;

/** Tickets are normally made automatically by PaymentService when a booking is fully paid. */
@Service
public class TicketService {

    private final TicketRepository ticketRepository;
    private final BookingRepository bookingRepository;

    public TicketService(
            TicketRepository ticketRepository,
            BookingRepository bookingRepository
    ) {
        this.ticketRepository = ticketRepository;
        this.bookingRepository = bookingRepository;
    }

    public List<Ticket> getAllTicket() {
        return ticketRepository.findAll();
    }

    public Ticket getTicketById(Integer id) {
        return ticketRepository.findById(id)
                .orElseThrow(() -> notFound("Ticket #" + id + " not found"));
    }

    private Booking loadConfirmedBooking(Ticket ticket) {
        require(ticket.getBooking() != null && ticket.getBooking().getBookingId() != null, "Booking is required");
        Booking booking = bookingRepository.findById(ticket.getBooking().getBookingId())
                .orElseThrow(() -> notFound("Booking not found"));
        if (!BookingService.CONFIRMED.equalsIgnoreCase(booking.getBookingStatus())) {
            throw badRequest("A ticket can only be issued for a confirmed (fully paid) booking");
        }
        return booking;
    }

    public Ticket createTicket(Ticket ticket) {
        ticket.setTicketId(null);   // the database makes the ID
        Booking booking = loadConfirmedBooking(ticket);
        if (ticketRepository.findByBooking_BookingId(booking.getBookingId()).isPresent()) {
            throw conflict("Booking #" + booking.getBookingId() + " already has a ticket");
        }
        ticket.setBooking(booking);
        ticket.setTicketNumber("TKT-" + booking.getBookingId());
        ticket.setTicketQrCode("TICKET-" + booking.getBookingId());
        return ticketRepository.save(ticket);
    }

    public Ticket updateTicket(Integer id, Ticket ticket) {
        Ticket existingTicket = getTicketById(id);
        Booking booking = loadConfirmedBooking(ticket);
        if (!booking.getBookingId().equals(existingTicket.getBooking().getBookingId())) {
            throw badRequest("A ticket cannot be moved to another booking");
        }
        require(!isBlank(ticket.getTicketNumber()), "Ticket number is required");
        existingTicket.setTicketNumber(ticket.getTicketNumber());
        existingTicket.setTicketQrCode(isBlank(ticket.getTicketQrCode())
                ? existingTicket.getTicketQrCode() : ticket.getTicketQrCode());
        return ticketRepository.save(existingTicket);
    }

    public boolean deleteTicketById(Integer id) {
        getTicketById(id);
        ticketRepository.deleteById(id);
        return true;
    }
}
