package com.busbooking.bus_booking_api.repository;

import com.busbooking.bus_booking_api.entity.Booking;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BookingRepository extends JpaRepository<Booking,Integer> {

    /** Is this seat taken on this trip? Cancelled bookings do not count. */
    boolean existsBySchedule_ScheduleIdAndBookingSeatNoAndBookingStatusNot(
            Integer scheduleId,
            String bookingSeatNo,
            String status
    );

    /** Same check, but ignoring the booking that is being edited. */
    boolean existsBySchedule_ScheduleIdAndBookingSeatNoAndBookingStatusNotAndBookingIdNot(
            Integer scheduleId,
            String bookingSeatNo,
            String status,
            Integer bookingId
    );

    boolean existsByCustomer_CustomerId(Integer customerId);

    boolean existsBySchedule_ScheduleId(Integer scheduleId);
}
