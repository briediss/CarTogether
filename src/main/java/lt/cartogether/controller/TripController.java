package lt.cartogether.controller;

import lt.cartogether.dto.CreateTripRequest;
import lt.cartogether.dto.TripMatch;
import lt.cartogether.dto.TripResponse;
import lt.cartogether.model.GeoPoint;
import lt.cartogether.model.Trip;
import lt.cartogether.model.User;
import lt.cartogether.repository.TripRepository;
import lt.cartogether.repository.UserRepository;
import lt.cartogether.service.LocationService;
import lt.cartogether.service.TenantService;
import lt.cartogether.service.TripMatchingService;
import lt.cartogether.service.TripService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/api/trips")
public class TripController {

    private final TripMatchingService tripMatchingService;
    private final TenantService tenantService;
    private final LocationService locationService;
    private final TripService tripService;
    private final UserRepository userRepository;
    private final TripRepository tripRepository;

    public TripController(TripMatchingService tripMatchingService, TenantService tenantService, LocationService locationService, TripService tripService, UserRepository userRepository, TripRepository tripRepository) {
        this.tripMatchingService = tripMatchingService;
        this.tenantService = tenantService;
        this.locationService = locationService;
        this.tripService = tripService;
        this.userRepository = userRepository;
        this.tripRepository = tripRepository;
    }

    private User getCurrentUser(Principal principal){

        User user = userRepository.findByEmail(principal.getName());

        if (user == null){
            throw new IllegalStateException("User not found");
        }

        return user;
    }

    @GetMapping("/search")
    public List<TripResponse> searchTrips(
            Principal principal,
            @RequestParam("departureCity") String departureCity,
            @RequestParam("arrivalCity") String arrivalCity,
            @RequestParam("departureTime") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime departureTime,
            @RequestParam("pickupLocation") String pickupLocation,
            @RequestParam("dropoffLocation") String dropoffLocation) {

        User user = getCurrentUser(principal);
        Long tenantId = user.getTenantId();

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

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Long createTrip(@RequestBody CreateTripRequest request, Principal principal){

        User user = userRepository.findByEmail(principal.getName());

        if (user == null){
            throw new IllegalStateException("User not found");
        }

        Trip trip = tripService.createTrip(request, user);

        return trip.getId();
    }

    @GetMapping("/mine")
    public List<TripResponse> getMyTrips(Principal principal){

        User user = userRepository.findByEmail(principal.getName());

        if (user == null){
            throw new IllegalStateException("User not found");
        }

        return tripRepository.findByDriver_Id(user.getId()).stream()
                .map(trip -> {
                    TripResponse response = new TripResponse(
                            trip.getId(),
                            trip.getDriverName(),
                            trip.getDepartureCity(),
                            trip.getArrivalCity(),
                            trip.getDepartureTime(),
                            trip.getAvailableSeats(),
                            trip.getDriverRating(),
                            tripMatchingService.calculatePrice(trip),
                            trip.getDetourMinutes()
                    );

                    response.setCancelled(Boolean.TRUE.equals(trip.getCancelled()));
                    return response;
                })
                .toList();
    }

    @PatchMapping("/{tripId}/cancel")
    public void cancelTrip(@PathVariable Long tripId, Principal principal){

        User user = userRepository.findByEmail(principal.getName());

        if (user == null) {
            throw new IllegalStateException("User not found");
        }

        tripService.cancelTrip(tripId, user);
    }
}

