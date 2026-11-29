package lt.cartogether.controller;

import lt.cartogether.model.Booking;
import lt.cartogether.model.Trip;
import lt.cartogether.model.User;
import lt.cartogether.repository.UserRepository;
import lt.cartogether.service.BookingService;
import lt.cartogether.service.TenantService;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.util.List;

@RestController
@RequestMapping("/api/bookings")
public class BookingController{

    private final BookingService bookingService;
    private final UserRepository userRepository;

    public BookingController(BookingService bookingService, UserRepository userRepository){
        this.bookingService = bookingService;
        this.userRepository = userRepository;
    }

    private User getCurrentUser(Principal principal){
        User user = userRepository.findByEmail(principal.getName());

        if (user == null){
            throw new IllegalStateException("User not found");
        }

        return user;
    }

    @PostMapping
    public Booking bookTrip(@RequestParam Long tripId, Principal principal){
        User user = getCurrentUser(principal);
        return bookingService.bookTripForUser(user.getTenantId(), tripId, user);
    }

    @GetMapping
    public List<Booking> getBookings(Principal principal){
        User user = getCurrentUser(principal);
        return bookingService.getBookingsForUser(user.getTenantId(), user.getId());
    }

    @PatchMapping("/{bookingId}/cancel")
    public Booking cancelBooking(@PathVariable Long bookingId, Principal principal){
        User user = getCurrentUser(principal);
        return bookingService.cancelBookingForUser(user.getTenantId(), bookingId, user.getId());
    }
}
