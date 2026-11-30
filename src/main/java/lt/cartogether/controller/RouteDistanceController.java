package lt.cartogether.controller;

import lt.cartogether.service.RouteDistanceService;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/routes")
public class RouteDistanceController {

    private final RouteDistanceService routeDistanceService;

    public RouteDistanceController(RouteDistanceService routeDistanceService){
        this.routeDistanceService = routeDistanceService;
    }

    @GetMapping("/distance")
    public double getDistance(
            @RequestParam double departureLat,
            @RequestParam double departureLon,
            @RequestParam double arrivalLat,
            @RequestParam double arrivalLon) {

        return routeDistanceService.calculateDistance(
                departureLat, departureLon, arrivalLat, arrivalLon);
    }
}
