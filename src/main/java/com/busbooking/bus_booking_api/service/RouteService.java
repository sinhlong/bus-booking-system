package com.busbooking.bus_booking_api.service;

import com.busbooking.bus_booking_api.entity.Route;
import com.busbooking.bus_booking_api.repository.RouteRepository;
import com.busbooking.bus_booking_api.repository.ScheduleRepository;
import org.springframework.stereotype.Service;

import java.util.List;

import static com.busbooking.bus_booking_api.exception.ApiErrors.*;

@Service
public class RouteService {
    private final RouteRepository routeRepository;
    private final ScheduleRepository scheduleRepository;

    public RouteService(RouteRepository routeRepository, ScheduleRepository scheduleRepository){
        this.routeRepository = routeRepository;
        this.scheduleRepository = scheduleRepository;
    }

    public List<Route> getAllRoute(){
        return routeRepository.findAll();
    }

    public Route getRouteById(Integer id){
        return routeRepository.findById(id)
                .orElseThrow(() -> notFound("Route #" + id + " not found"));
    }

    private void validate(Route r){
        require(!isBlank(r.getRouteOrigin()), "Origin is required");
        require(!isBlank(r.getRouteDestination()), "Destination is required");
        require(!r.getRouteOrigin().trim().equalsIgnoreCase(r.getRouteDestination().trim()),
                "Origin and destination must be different");
        require(r.getRouteDistance() != null && r.getRouteDistance() > 0, "Distance must be greater than 0");
        r.setRouteOrigin(r.getRouteOrigin().trim());
        r.setRouteDestination(r.getRouteDestination().trim());
    }

    public Route createRoute(Route route){
        route.setRouteId(null);   // the database makes the ID
        validate(route);
        return routeRepository.save(route);
    }

    public Route updateRoute(Integer id, Route route){
        Route existingRoute = getRouteById(id);
        validate(route);
        existingRoute.setRouteOrigin(route.getRouteOrigin());
        existingRoute.setRouteDestination(route.getRouteDestination());
        existingRoute.setRouteDistance(route.getRouteDistance());
        return routeRepository.save(existingRoute);
    }

    public boolean deleteRoute(Integer id){
        getRouteById(id);
        if (scheduleRepository.existsByRoute_RouteId(id)) {
            throw conflict("This route is used in schedules and cannot be deleted");
        }
        routeRepository.deleteById(id);
        return true;
    }
}
