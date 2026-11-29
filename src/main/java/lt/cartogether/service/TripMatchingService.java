package lt.cartogether.service;

import lt.cartogether.model.Trip;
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

    public TripMatchingService(TripRepository tripRepository) {
        this.tripRepository = tripRepository;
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
                .filter(trip -> trip.getDriverRating() >= MIN_DRIVER_RATING)
                .filter(trip -> trip.getDetourMinutes() != null && trip.getDetourMinutes() <= MAX_DETOUR_MINUTES)
                .filter(trip -> isTimeSuitable(trip.getDepartureTime(), departureTime))
                .sorted(Comparator.comparingLong((Trip trip) -> Math.abs(Duration.between(departureTime, trip.getDepartureTime()).toSeconds()))
                .thenComparingInt(trip -> trip.getDetourMinutes())
                .thenComparingDouble(trip -> calculatePrice(trip)))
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
