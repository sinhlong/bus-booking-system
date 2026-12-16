package com.busbooking.bus_booking_api.service;

import com.busbooking.bus_booking_api.entity.Bus;
import com.busbooking.bus_booking_api.entity.Driver;
import com.busbooking.bus_booking_api.entity.Route;
import com.busbooking.bus_booking_api.entity.Schedule;
import com.busbooking.bus_booking_api.repository.BookingRepository;
import com.busbooking.bus_booking_api.repository.BusRepository;
import com.busbooking.bus_booking_api.repository.DriverRepository;
import com.busbooking.bus_booking_api.repository.RouteRepository;
import com.busbooking.bus_booking_api.repository.ScheduleRepository;
import org.springframework.stereotype.Service;

import java.time.LocalTime;
import java.util.List;

import static com.busbooking.bus_booking_api.exception.ApiErrors.*;

@Service
public class ScheduleService {
    private final ScheduleRepository scheduleRepository;
    private final RouteRepository routeRepository;
    private final BusRepository busRepository;
    private final DriverRepository driverRepository;
    private final BookingRepository bookingRepository;

    public ScheduleService(
            ScheduleRepository scheduleRepository,
            RouteRepository routeRepository,
            BusRepository busRepository,
            DriverRepository driverRepository,
            BookingRepository bookingRepository
    ){
        this.scheduleRepository = scheduleRepository;
        this.routeRepository = routeRepository;
        this.busRepository = busRepository;
        this.driverRepository = driverRepository;
        this.bookingRepository = bookingRepository;
    }

    public List<Schedule> getAllSchedule(){
        return scheduleRepository.findAll();
    }

    public Schedule getScheduleById(Integer id){
        return scheduleRepository.findById(id)
                .orElseThrow(() -> notFound("Schedule #" + id + " not found"));
    }

    public Schedule createSchedule(Schedule schedule){
        schedule.setScheduleId(null);   // the database makes the ID
        setScheduleRelations(schedule);
        validate(schedule, null);
        return scheduleRepository.save(schedule);
    }

    public Schedule updateSchedule(Integer id, Schedule schedule){
        Schedule existingSchedule = getScheduleById(id);
        setScheduleRelations(schedule);
        validate(schedule, id);

        existingSchedule.setRoute(schedule.getRoute());
        existingSchedule.setDriver(schedule.getDriver());
        existingSchedule.setBus(schedule.getBus());
        existingSchedule.setDepartDate(schedule.getDepartDate());
        existingSchedule.setDepartTime(schedule.getDepartTime());
        existingSchedule.setPrice(schedule.getPrice());
        existingSchedule.setArriveTime(schedule.getArriveTime());

        return scheduleRepository.save(existingSchedule);
    }

    public boolean deleteSchedule(Integer id){
        getScheduleById(id);
        if (bookingRepository.existsBySchedule_ScheduleId(id)) {
            throw conflict("Schedule #" + id + " has bookings and cannot be deleted");
        }
        scheduleRepository.deleteById(id);
        return true;
    }

    private void setScheduleRelations(Schedule schedule){
        require(schedule.getRoute() != null && schedule.getRoute().getRouteId() != null, "Please select a route");
        require(schedule.getBus() != null && schedule.getBus().getBusId() != null, "Please select a bus");
        require(schedule.getDriver() != null && schedule.getDriver().getDriverId() != null, "Please select a driver");

        Driver driver = driverRepository.findById(schedule.getDriver().getDriverId())
                .orElseThrow(() -> notFound("Driver not found"));
        Route route = routeRepository.findById(schedule.getRoute().getRouteId())
                .orElseThrow(() -> notFound("Route not found"));
        Bus bus = busRepository.findById(schedule.getBus().getBusId())
                .orElseThrow(() -> notFound("Bus not found"));

        schedule.setBus(bus);
        schedule.setDriver(driver);
        schedule.setRoute(route);
    }

    private void validate(Schedule s, Integer ignoreId){
        require(s.getDepartDate() != null, "Departure date is required");
        require(s.getDepartTime() != null, "Departure time is required");
        require(s.getArriveTime() != null, "Arrival time is required");
        require(!s.getDepartTime().equals(s.getArriveTime()), "Arrival time must be different from departure time");
        require(s.getPrice() != null && s.getPrice() > 0, "Price must be greater than 0");

        // The same bus or driver cannot be on two trips at the same time.
        for (Schedule other : scheduleRepository.findByBus_BusIdAndDepartDate(s.getBus().getBusId(), s.getDepartDate())) {
            if (!other.getScheduleId().equals(ignoreId) && overlaps(s, other)) {
                throw conflict("Bus " + s.getBus().getBusPlateNo() + " already has trip #" + other.getScheduleId() + " at that time");
            }
        }
        for (Schedule other : scheduleRepository.findByDriver_DriverIdAndDepartDate(s.getDriver().getDriverId(), s.getDepartDate())) {
            if (!other.getScheduleId().equals(ignoreId) && overlaps(s, other)) {
                throw conflict("Driver " + s.getDriver().getDriverName() + " already has trip #" + other.getScheduleId() + " at that time");
            }
        }
    }

    /** Trip time in minutes; if arrival is earlier than departure the trip ends the next day. */
    private static int[] range(Schedule s){
        int start = minutes(s.getDepartTime());
        int end = minutes(s.getArriveTime());
        if (end <= start) {
            end += 24 * 60;
        }
        return new int[]{start, end};
    }

    private static boolean overlaps(Schedule a, Schedule b){
        int[] x = range(a);
        int[] y = range(b);
        return x[0] < y[1] && y[0] < x[1];
    }

    private static int minutes(LocalTime t){
        return t.getHour() * 60 + t.getMinute();
    }
}
