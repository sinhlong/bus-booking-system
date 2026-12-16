package com.busbooking.bus_booking_api.service;

import com.busbooking.bus_booking_api.entity.Driver;
import com.busbooking.bus_booking_api.repository.DriverRepository;
import com.busbooking.bus_booking_api.repository.ScheduleRepository;
import org.springframework.stereotype.Service;

import java.util.List;

import static com.busbooking.bus_booking_api.exception.ApiErrors.*;

@Service
public class DriverService {
    private final DriverRepository driverRepository;
    private final ScheduleRepository scheduleRepository;

    public DriverService(DriverRepository driverRepository, ScheduleRepository scheduleRepository){
        this.driverRepository = driverRepository;
        this.scheduleRepository = scheduleRepository;
    }

    public List<Driver> getAllDriver(){
        return driverRepository.findAll();
    }

    public Driver getDriverById(Integer id){
        return driverRepository.findById(id)
                .orElseThrow(() -> notFound("Driver #" + id + " not found"));
    }

    private void validate(Driver d){
        require(!isBlank(d.getDriverName()), "Driver name is required");
        require(isValidPhone(d.getDriverNumberPhone()), "Phone number must be 8 to 10 digits");
        require(!isBlank(d.getDriverLicenseNo()), "License number is required");
        require(!isBlank(d.getDriverExperience()), "Experience is required");
        require(!isBlank(d.getDriverAddress()), "Address is required");
        d.setDriverName(d.getDriverName().trim());
        d.setDriverNumberPhone(d.getDriverNumberPhone().trim());
    }

    public Driver createDriver(Driver driver){
        driver.setDriverId(null);   // the database makes the ID
        validate(driver);
        return driverRepository.save(driver);
    }

    public Driver updateDriver(Integer id, Driver driver){
        Driver existingDriver = getDriverById(id);
        validate(driver);

        existingDriver.setDriverName(driver.getDriverName());
        existingDriver.setDriverNumberPhone(driver.getDriverNumberPhone());
        existingDriver.setDriverLicenseNo(driver.getDriverLicenseNo());
        existingDriver.setDriverExperience(driver.getDriverExperience());
        existingDriver.setDriverAddress(driver.getDriverAddress());

        return driverRepository.save(existingDriver);
    }

    public boolean deleteDriver(Integer id){
        getDriverById(id);
        if (scheduleRepository.existsByDriver_DriverId(id)) {
            throw conflict("This driver is assigned to schedules and cannot be deleted");
        }
        driverRepository.deleteById(id);
        return true;
    }
}
