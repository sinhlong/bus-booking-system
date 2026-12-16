package com.busbooking.bus_booking_api.repository;


import com.busbooking.bus_booking_api.entity.Schedule;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;

public interface ScheduleRepository extends JpaRepository<Schedule,Integer> {

    boolean existsByBus_BusId(Integer busId);

    boolean existsByDriver_DriverId(Integer driverId);

    boolean existsByRoute_RouteId(Integer routeId);

    List<Schedule> findByBus_BusIdAndDepartDate(Integer busId, LocalDate departDate);

    List<Schedule> findByDriver_DriverIdAndDepartDate(Integer driverId, LocalDate departDate);
}
