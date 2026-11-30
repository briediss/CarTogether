package lt.cartogether.controller;

import lt.cartogether.dto.CreateTripRequest;
import lt.cartogether.dto.TripMatch;
import lt.cartogether.dto.TripResponse;
import lt.cartogether.model.GeoPoint;
import lt.cartogether.model.Trip;
import lt.cartogether.model.User;
import lt.cartogether.repository.TripRepository;
import lt.cartogether.repository.UserRepository;
import lt.cartogether.service.TenantService;
import lt.cartogether.service.TripMatchingService;
import lt.cartogether.service.TripService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.security.Principal;
import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/api/trips")
public class TripController {

    private final TripMatchingService tripMatchingService;
    private final TenantService tenantService;
    private final TripService tripService;
    private final UserRepository userRepository;
    private final TripRepository tripRepository;

    public TripController(TripMatchingService tripMatchingService, TenantService tenantService, TripService tripService, UserRepository userRepository, TripRepository tripRepository) {
        this.tripMatchingService = tripMatchingService;
        this.tenantService = tenantService;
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

    private boolean isInLithuaniaBounds(double lat, double lon){
        return Double.isFinite(lat) && Double.isFinite(lon) && lat >= 53.8 && lat <= 56.5 && lon >= 20.8 && lon <= 26.9;
    }

    @GetMapping("/search")
    public List<TripResponse> searchTrips(
            Principal principal,
            @RequestParam("departureCity") String departureCity,
            @RequestParam("arrivalCity") String arrivalCity,
            @RequestParam("departureTime") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime departureTime,
            @RequestParam("pickupLat") double pickupLat,
            @RequestParam("pickupLon") double pickupLon,
            @RequestParam("dropoffLat") double dropoffLat,
            @RequestParam("dropoffLon") double dropoffLon) {

        User user = getCurrentUser(principal);
        Long tenantId = user.getTenantId();

        if (!isInLithuaniaBounds(pickupLat, pickupLon) || !isInLithuaniaBounds(dropoffLat, dropoffLon)){
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid Lithuanian coordinates");
        }

        GeoPoint pickup = new GeoPoint(pickupLat, pickupLon);
        GeoPoint dropoff = new GeoPoint(dropoffLat, dropoffLon);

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

