package lt.cartogether.service;

import lt.cartogether.dto.TripMatch;
import lt.cartogether.model.GeoPoint;
import lt.cartogether.model.Trip;
import lt.cartogether.repository.TenantSettingsRepository;
import lt.cartogether.repository.TripRepository;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;

@Service
public class TripMatchingService {

    private static final int MAX_TIME_DIFFERENCE_MINUTES = 30;
    private static final int MAX_DETOUR_MINUTES = 15;
    private static final double MIN_DRIVER_RATING = 3.0;

    private static final double KM_PER_FUEL_CONSUMPTION = 100.0;
    private static final double CENTS_PER_EURO = 100.0;
    private static final int DRIVER_COUNT = 1;

    private final TripRepository tripRepository;
    private final DetourService detourService;
    private final TenantSettingsRepository tenantSettingsRepository;

    public TripMatchingService(TripRepository tripRepository, DetourService detourService, TenantSettingsRepository tenantSettingsRepository){
        this.tripRepository = tripRepository;
        this.detourService = detourService;
        this.tenantSettingsRepository = tenantSettingsRepository;
    }

    public List<Trip> searchTrips(Long tenantId, String departureCity, String arrivalCity, LocalDateTime departureTime){

        if (tenantId == null || departureCity == null || arrivalCity == null || departureTime == null){
            throw new IllegalArgumentException("Missing search parameters");
        }

        if (departureCity.isBlank() || arrivalCity.isBlank()){
            throw new IllegalArgumentException("Cities cannot be empty");
        }

        if (departureCity.equalsIgnoreCase(arrivalCity)){
            throw new IllegalArgumentException("Departure and arrival cities must be different");
        }

        return tripRepository.findByTenantId(tenantId).stream()
                .filter(trip -> trip.getDepartureCity().equalsIgnoreCase(departureCity))
                .filter(trip -> trip.getArrivalCity().equalsIgnoreCase(arrivalCity))
                .filter(trip -> trip.getAvailableSeats() > 0)
                .filter(trip -> !Boolean.TRUE.equals(trip.getCancelled()))
                .filter(trip -> trip.getDriverRating() >= MIN_DRIVER_RATING)
                .filter(trip -> trip.getDetourMinutes() <= MAX_DETOUR_MINUTES)
                .filter(trip -> isTimeSuitable(trip.getDepartureTime(), departureTime))
                .sorted(Comparator.comparingLong((Trip trip) -> Math.abs(Duration.between(departureTime, trip.getDepartureTime()).toSeconds()))
                        .thenComparingInt(Trip::getDetourMinutes)
                        .thenComparingDouble(this::calculatePrice))
                .toList();
    }

    private int getMaxDetourMinutes(Long tenantId) {
        return tenantSettingsRepository.findById(tenantId)
                .orElseThrow(() -> new IllegalStateException("Tenant settings not found"))
                .getMaxDetourMinutes();
    }

    public List<TripMatch> searchTripsWithDetour(Long tenantId, String departureCity, String arrivalCity, LocalDateTime departureTime, GeoPoint pickup, GeoPoint dropoff){

        if (tenantId == null || departureCity == null || arrivalCity == null || departureTime == null || pickup == null || dropoff == null){
            throw new IllegalArgumentException("Missing search parameters");
        }

        if (departureCity.isBlank() || arrivalCity.isBlank()){
            throw new IllegalArgumentException("Cities cannot be empty");
        }

        if (departureCity.equalsIgnoreCase(arrivalCity)){
            throw new IllegalArgumentException("Departure and arrival cities must be different");
        }

        int maxDetourMinutes = getMaxDetourMinutes(tenantId);

        return tripRepository.findByTenantId(tenantId).stream()
                .filter(trip -> trip.getDepartureCity().equalsIgnoreCase(departureCity))
                .filter(trip -> trip.getArrivalCity().equalsIgnoreCase(arrivalCity))
                .filter(trip -> trip.getAvailableSeats() > 0)
                .filter(trip -> !Boolean.TRUE.equals(trip.getCancelled()))
                .filter(trip -> trip.getDriverRating() >= MIN_DRIVER_RATING)
                .filter(trip -> isTimeSuitable(trip.getDepartureTime(), departureTime))
                .filter(trip -> trip.getDepartureLatitude() != null && trip.getDepartureLongitude() != null && trip.getArrivalLatitude() != null && trip.getArrivalLongitude() != null)
                .map(trip -> {
                    GeoPoint start = new GeoPoint(trip.getDepartureLatitude(), trip.getDepartureLongitude());
                    GeoPoint end = new GeoPoint(trip.getArrivalLatitude(), trip.getArrivalLongitude());

                    double detour = detourService.calculateDetour(start, end, pickup, dropoff);

                    return new TripMatch(trip, detour);
                })
                .filter(match -> match.detourMinutes() <= maxDetourMinutes)
                .sorted(Comparator.comparingLong((TripMatch match) -> Math.abs(Duration.between(departureTime, match.trip().getDepartureTime()).toSeconds()))
                        .thenComparingDouble(TripMatch::detourMinutes)
                        .thenComparingDouble(match -> calculatePrice(match.trip())))
                .toList();
    }

    private boolean isTimeSuitable(LocalDateTime tripTime, LocalDateTime requestedTime){

        long difference = Math.abs(Duration.between(requestedTime, tripTime).toMinutes());
        return difference <= MAX_TIME_DIFFERENCE_MINUTES;
    }

    public double calculatePrice(Trip trip){
        double fuelCost = trip.getDistanceKm()/KM_PER_FUEL_CONSUMPTION  * trip.getFuelConsumption() * trip.getFuelPrice();
        return Math.round(fuelCost / (trip.getTotalSeats() + DRIVER_COUNT) * CENTS_PER_EURO) / CENTS_PER_EURO;
    }
}
