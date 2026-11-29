package lt.cartogether.controller;

import lt.cartogether.dto.TripMatch;
import lt.cartogether.dto.TripResponse;
import lt.cartogether.model.GeoPoint;
import lt.cartogether.model.Trip;
import lt.cartogether.service.LocationService;
import lt.cartogether.service.TenantService;
import lt.cartogether.service.TripMatchingService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/api/trips")
public class TripController {

    private final TripMatchingService tripMatchingService;
    private final TenantService tenantService;
    private final LocationService locationService;

    public TripController(TripMatchingService tripMatchingService, TenantService tenantService, LocationService locationService) {
        this.tripMatchingService = tripMatchingService;
        this.tenantService = tenantService;
        this.locationService = locationService;
    }

    @GetMapping("/search")
    public List<TripResponse> searchTrips(
            @RequestHeader("X-API-Key") String apiKey,
            @RequestParam("departureCity") String departureCity,
            @RequestParam("arrivalCity") String arrivalCity,
            @RequestParam("departureTime") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime departureTime,
            @RequestParam("pickupLocation") String pickupLocation,
            @RequestParam("dropoffLocation") String dropoffLocation) {

        Long tenantId = tenantService.getTenantId(apiKey);

        GeoPoint pickup = locationService.getLocation(pickupLocation);
        GeoPoint dropoff = locationService.getLocation(dropoffLocation);

        List<TripMatch> trips = tripMatchingService.searchTripsWithDetour(tenantId, departureCity, arrivalCity, departureTime, pickup, dropoff);

        return trips.stream().map(match -> new TripResponse(
                match.trip().getId(),
                match.trip().getDriverName(),
                match.trip().getDepartureCity(),
                match.trip().getArrivalCity(),
                match.trip().getDepartureTime(),
                match.trip().getAvailableSeats(),
                match.trip().getDriverRating(),
                tripMatchingService.calculatePrice(match.trip()),
                (int) Math.round(match.detourMinutes())
        )).toList();
    }
}

