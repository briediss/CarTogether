package lt.cartogether;

import lt.cartogether.model.Role;
import lt.cartogether.model.Trip;
import lt.cartogether.model.User;
import lt.cartogether.repository.BookingRepository;
import lt.cartogether.repository.TripRepository;
import lt.cartogether.repository.UserRepository;
import lt.cartogether.service.BookingService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.*;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@ActiveProfiles("concurrency")
class BookingConcurrencyIT {

    @Autowired
    private BookingService bookingService;

    @Autowired
    private TripRepository tripRepository;

    @Autowired
    private BookingRepository bookingRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void fiftyUsersCannotOverbookOneSeat() throws Exception{

        String databaseName = jdbcTemplate.queryForObject("SELECT current_database()", String.class);

        assertEquals("cartogether_concurrency_test", databaseName, "Test must run on the separate concurrency database");

        int userCount = 50;
        Long tenantId = 1L;
        String testId = UUID.randomUUID().toString();

        List<User> users = new ArrayList<>();

        for (int i = 0; i < userCount; i++){
            User user = new User();
            user.setTenantId(tenantId);
            user.setName("Test User " + i);
            user.setEmail("test-" + i + "-" + testId + "@example.com");
            user.setPasswordHash("test-password");
            user.setRole(Role.USER);

            users.add(userRepository.save(user));
        }

        Trip trip = new Trip();
        trip.setTenantId(tenantId);
        trip.setDriverName("Test Driver");
        trip.setDriver(users.get(0));
        trip.setDepartureCity("Vilnius");
        trip.setArrivalCity("Kaunas");
        trip.setDepartureTime(LocalDateTime.now().plusDays(1));
        trip.setTotalSeats(1);
        trip.setAvailableSeats(1);
        trip.setDriverRating(5.0);
        trip.setCancelled(false);

        trip = tripRepository.saveAndFlush(trip);

        Long tripId = trip.getId();

        ExecutorService executor = Executors.newFixedThreadPool(userCount);
        CountDownLatch ready = new CountDownLatch(userCount);
        CountDownLatch start = new CountDownLatch(1);

        List<Future<Boolean>> results = new ArrayList<>();

        try {
            for (User user : users) {
                results.add(executor.submit(() -> {
                    ready.countDown();
                    start.await();

                    try {
                        bookingService.bookTripForUser(tenantId, tripId, user);
                        return true;
                    } catch (IllegalStateException e) {
                        return false;
                    }
                }));
            }

            assertTrue(ready.await(20, TimeUnit.SECONDS), "Not all threads became ready");

            long startTime = System.nanoTime();
            start.countDown();

            int successful = 0;
            int rejected = 0;

            for (Future<Boolean> result : results) {
                if (result.get(60, TimeUnit.SECONDS)) {
                    successful++;
                } else {
                    rejected++;
                }
            }

            long duration = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - startTime);

            Trip updatedTrip = tripRepository.findById(tripId).orElseThrow();

            long bookingCount = bookingRepository.findByTenantId(tenantId)
                    .stream()
                    .filter(booking -> booking.getTrip().getId().equals(tripId))
                    .filter(booking -> !booking.isCancelled())
                    .count();

            System.out.println("===== CONCURRENCY TEST =====");
            System.out.println("Users: " + userCount);
            System.out.println("Successful bookings: " + successful);
            System.out.println("Rejected bookings: " + rejected);
            System.out.println("Remaining seats: " + updatedTrip.getAvailableSeats());
            System.out.println("Saved bookings: " + bookingCount);
            System.out.println("Duration: " + duration + " ms");
            System.out.println("============================");

            assertEquals(1, successful);
            assertEquals(49, rejected);
            assertEquals(0, updatedTrip.getAvailableSeats());
            assertEquals(1, bookingCount);

        } finally {
            start.countDown();
            executor.shutdownNow();

            if (!executor.awaitTermination(60, TimeUnit.SECONDS)){
                executor.shutdownNow();
                throw new IllegalStateException("Test threads did not finish");
            }

            jdbcTemplate.update("DELETE FROM booking WHERE trip_id = ?", tripId);
            jdbcTemplate.update("DELETE FROM trip WHERE id = ?", tripId);

            for (User user : users) {
                jdbcTemplate.update("DELETE FROM app_user WHERE id = ?", user.getId());
            }

            System.out.println("Test data cleaned up successfully");
        }
    }
}
