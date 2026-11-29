package lt.cartogether.service;

import lt.cartogether.model.GeoPoint;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class DetourService {

    private final RouteService routeService;

    public DetourService(RouteService routeService){
        this.routeService = routeService;
    }

    public double calculateDetour(GeoPoint start, GeoPoint end, GeoPoint pickup, GeoPoint dropoff){

        if (start == null || end == null || pickup == null || dropoff == null){
            throw new IllegalArgumentException("Route points cannot be null");
        }

        double originalDuration = routeService.calculateDuration(List.of(start, end));

        double passengerDuration = routeService.calculateDuration(List.of(start, pickup, dropoff, end));

        return Math.max(0, passengerDuration - originalDuration);
    }
}
