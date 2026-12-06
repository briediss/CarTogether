package lt.cartogether;

import lt.cartogether.model.Booking;
import lt.cartogether.model.Trip;
import lt.cartogether.model.User;
import lt.cartogether.repository.BookingRepository;
import lt.cartogether.repository.TripRepository;
import lt.cartogether.repository.UserRepository;
import lt.cartogether.service.BookingService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:booking_cancellation_test;DB_CLOSE_DELAY=-1",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})

public class BookingCancellationIntegrationTest {

    @Autowired
    private BookingService bookingService;

    @Autowired
    private BookingRepository bookingRepository;

    @Autowired
    private TripRepository tripRepository;

    @Autowired
    private UserRepository userRepository;

    @Test
    void cancellationRollbackWhenSeatCannotBeReturned() {

        Trip trip = new Trip();
        trip.setTenantId(1L);
        trip.setDriverName("Test Driver");
        trip.setDepartureCity("Vilnius");
        trip.setArrivalCity("Kaunas");
        trip.setDepartureTime(LocalDateTime.now().plusDays(1));
        trip.setTotalSeats(2);
        trip.setAvailableSeats(2);

        trip = tripRepository.saveAndFlush(trip);

        User user = new User();
        user.setTenantId(1L);
        user.setName("Test User");
        user.setEmail("rollback-test@example.com");
        user.setPasswordHash("test-hash");
        user = userRepository.saveAndFlush(user);

        Booking booking = new Booking();
        booking.setUser(user);
        booking.setTenantId(1L);
        booking.setTrip(trip);
        booking.setBookingTime(LocalDateTime.now());
        booking.setCancelled(false);

        booking = bookingRepository.saveAndFlush(booking);

        Long bookingId = booking.getId();
        Long userId = user.getId();

        assertThrows(IllegalStateException.class, () -> bookingService.cancelBookingForUser(1L, bookingId, userId));

        Booking savedBooking = bookingRepository.findByIdAndTenantIdAndUser_Id(bookingId, 1L, userId).orElseThrow();

        assertFalse(savedBooking.isCancelled());

        Trip savedTrip = tripRepository.findById(trip.getId()).orElseThrow();

        assertEquals(2, savedTrip.getAvailableSeats());
    }
}
