package lt.cartogether.service;

import jakarta.transaction.Transactional;
import lt.cartogether.dto.CreateTripRequest;
import lt.cartogether.model.GeoPoint;
import lt.cartogether.model.Trip;
import lt.cartogether.model.User;
import lt.cartogether.repository.BookingRepository;
import lt.cartogether.repository.TripRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

@Service
public class TripService {

    private static final int MAX_SEATS = 8;
    private static final double INITIAL_DRIVER_RATING = 3.0;

    private final TripRepository tripRepository;
    private final BookingRepository bookingRepository;

    public TripService(TripRepository tripRepository, BookingRepository bookingRepository) {
        this.tripRepository = tripRepository;
        this.bookingRepository = bookingRepository;
    }

    @Transactional
    public Trip createTrip(CreateTripRequest request, User user){

        if (request == null || user == null || user.getTenantId() == null){
            throw new IllegalArgumentException("Invalid trip data");
        }

        if (request.getDepartureCity() == null || request.getArrivalCity() == null || request.getDepartureTime() == null){
            throw new IllegalArgumentException("Missing trip information");
        }

        String departureCity = request.getDepartureCity().trim();
        String arrivalCity = request.getArrivalCity().trim();

        if (departureCity.equalsIgnoreCase(arrivalCity)){
            throw new IllegalArgumentException("Cities must be different");
        }

        if (!request.getDepartureTime().isAfter(LocalDateTime.now())){
            throw new IllegalArgumentException("Departure time must be in the future");
        }

        if (request.getTotalSeats() < 1 || request.getTotalSeats() > MAX_SEATS){
            throw new IllegalArgumentException("Invalid number of seats");
        }

        if (!Double.isFinite(request.getDistanceKm()) || !Double.isFinite(request.getFuelConsumption()) || !Double.isFinite(request.getFuelPrice()) || request.getDistanceKm() <= 0 || request.getFuelConsumption() <= 0 || request.getFuelPrice() <= 0){
            throw new IllegalArgumentException("Invalid fuel or distance values");
        }

        GeoPoint start = getCityCoordinates(departureCity);
        GeoPoint end = getCityCoordinates(arrivalCity);

        Trip trip = new Trip();
        trip.setTenantId(user.getTenantId());
        trip.setDriver(user);
        trip.setDriverName(user.getName());
        trip.setDepartureCity(departureCity);
        trip.setArrivalCity(arrivalCity);
        trip.setDepartureTime(request.getDepartureTime());
        trip.setTotalSeats(request.getTotalSeats());
        trip.setAvailableSeats(request.getTotalSeats());
        trip.setDistanceKm(request.getDistanceKm());
        trip.setFuelConsumption(request.getFuelConsumption());
        trip.setFuelPrice(request.getFuelPrice());
        trip.setDriverRating(INITIAL_DRIVER_RATING);
        trip.setDetourMinutes(0);

        trip.setDepartureLatitude(start.getLatitude());
        trip.setDepartureLongitude(start.getLongitude());
        trip.setArrivalLatitude(end.getLatitude());
        trip.setArrivalLongitude(end.getLongitude());

        return tripRepository.save(trip);
    }

    private GeoPoint getCityCoordinates(String city){

        switch (city.toLowerCase()){
            case "vilnius":
                return new GeoPoint(54.6872, 25.2797);
            case "kaunas":
                return new GeoPoint(54.8985, 23.9036);
            case "klaipėda":
            case "klaipeda":
                return new GeoPoint(55.7033, 21.1443);
            default:
                throw new IllegalArgumentException("Unknown city");
        }
    }

    @Transactional
    public void cancelTrip(Long tripId, User user){

        if (tripId == null || user == null || user.getTenantId() == null){
            throw new IllegalArgumentException("Invalid trip data");
        }

        Trip trip = tripRepository.findByIdAndTenantId(tripId, user.getTenantId()).orElseThrow(() -> new IllegalArgumentException("Trip not found"));

        if (trip.getDriver() == null || !trip.getDriver().getId().equals(user.getId())){
            throw new org.springframework.security.access.AccessDeniedException("You cannot cancel this trip");
        }

        if (Boolean.TRUE.equals(trip.getCancelled())) {
            throw new IllegalStateException("Trip already cancelled");
        }

        trip.setCancelled(true);
        tripRepository.saveAndFlush(trip);

        bookingRepository.cancelBookingsForTrip(tripId);
    }
}
