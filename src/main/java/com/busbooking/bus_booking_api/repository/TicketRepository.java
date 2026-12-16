package com.busbooking.bus_booking_api.repository;

import com.busbooking.bus_booking_api.entity.Ticket;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface TicketRepository extends JpaRepository<Ticket, Integer> {
    Optional<Ticket> findByBooking_BookingId(Integer bookingId);
}
