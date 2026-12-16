package com.busbooking.bus_booking_api.service;

import com.busbooking.bus_booking_api.entity.Bus;
import com.busbooking.bus_booking_api.repository.BusRepository;
import com.busbooking.bus_booking_api.repository.ScheduleRepository;
import org.springframework.stereotype.Service;

import java.util.List;

import static com.busbooking.bus_booking_api.exception.ApiErrors.*;

@Service
public class BusService {
    private final BusRepository busRepository;
    private final ScheduleRepository scheduleRepository;

    public BusService(BusRepository busRepository, ScheduleRepository scheduleRepository){
        this.busRepository = busRepository;
        this.scheduleRepository = scheduleRepository;
    }

    public List<Bus> getAllBus(){
        return busRepository.findAll();
    }

    public Bus getBusById(Integer id){
        return busRepository.findById(id)
                .orElseThrow(() -> notFound("Bus #" + id + " not found"));
    }

    private void validate(Bus bus){
        require(!isBlank(bus.getBusPlateNo()), "Plate number is required");
        require(!isBlank(bus.getBusType()), "Bus type is required");
        require(bus.getBusTotalSeat() != null && bus.getBusTotalSeat() >= 1 && bus.getBusTotalSeat() <= 80,
                "Total seats must be between 1 and 80");
        require(!isBlank(bus.getBusStatus()), "Bus status is required");
        bus.setBusPlateNo(bus.getBusPlateNo().trim());
    }

    public Bus createBus(Bus bus){
        bus.setBusId(null);   // the database makes the ID
        validate(bus);
        return busRepository.save(bus);
    }

    public Bus updateBus(Integer id, Bus bus){
        Bus existingBus = getBusById(id);
        validate(bus);
        existingBus.setBusPlateNo(bus.getBusPlateNo());
        existingBus.setBusType(bus.getBusType());
        existingBus.setBusStatus(bus.getBusStatus());
        existingBus.setBusTotalSeat(bus.getBusTotalSeat());
        return busRepository.save(existingBus);
    }

    public boolean deleteBus(Integer id){
        getBusById(id);
        if (scheduleRepository.existsByBus_BusId(id)) {
            throw conflict("This bus is used in schedules and cannot be deleted. Set its status to Inactive instead.");
        }
        busRepository.deleteById(id);
        return true;
    }
}
