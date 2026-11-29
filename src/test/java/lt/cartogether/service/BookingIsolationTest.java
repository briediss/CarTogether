package lt.cartogether.service;

import lt.cartogether.exception.TripNotFoundException;
import lt.cartogether.model.Booking;
import lt.cartogether.model.Trip;
import lt.cartogether.model.User;
import lt.cartogether.repository.BookingRepository;
import lt.cartogether.repository.TripRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class BookingIsolationTest {

    private BookingService bookingService;
    private TripRepository tripRepository;
    private BookingRepository bookingRepository;

    private User titas;
    private User tomas;

    @BeforeEach
    void setUp() {
        tripRepository = mock(TripRepository.class);
        bookingRepository = mock(BookingRepository.class);

        bookingService = new BookingService(tripRepository, bookingRepository);

        titas = new User();
        titas.setId(1L);
        titas.setTenantId(1L);

        tomas = new User();
        tomas.setId(2L);
        tomas.setTenantId(2L);
    }

    @Test
    void tomasCannotBookTitasTenantTrip(){
        Long tripId = 9L;

        when(tripRepository.findByIdAndTenantId(tripId, 2L))
                .thenReturn(Optional.empty());

        assertThrows(TripNotFoundException.class, () -> bookingService.bookTripForUser(2L, tripId, tomas));

        verify(tripRepository, never()).reserveSeat(anyLong(), anyLong());
        verify(bookingRepository, never()).save(any());
    }

    @Test
    void userCanBookTripFromOwnTenant(){
        Long tripId = 9L;

        Trip trip = new Trip();
        trip.setId(tripId);
        trip.setTenantId(1L);

        when(tripRepository.findByIdAndTenantId(tripId, 1L)).thenReturn(Optional.of(trip));

        when(tripRepository.reserveSeat(tripId, 1L)).thenReturn(1);

        when(bookingRepository.save(any(Booking.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Booking booking = bookingService.bookTripForUser(1L, tripId, titas);

        assertEquals(1L, booking.getTenantId());
        assertEquals(titas, booking.getUser());
        assertEquals(trip, booking.getTrip());
        assertFalse(booking.isCancelled());

        verify(tripRepository).reserveSeat(tripId, 1L);
        verify(bookingRepository).save(any(Booking.class));
    }

    @Test
    void tomasCannotCancelTitasBooking(){
        Long bookingId = 5L;

        when(bookingRepository.findByIdAndTenantIdAndUser_Id(bookingId, 2L, 2L)).thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class, () -> bookingService.cancelBookingForUser(2L, bookingId, tomas.getId()));

        verify(bookingRepository, never()).cancelBookingForUser(anyLong(), anyLong(), anyLong());
        verify(tripRepository, never()).returnSeat(anyLong(), anyLong());
    }

    @Test
    void tenantIdCannotBeChangedInBookingRequest(){
        Long tripId = 9L;

        assertThrows(IllegalArgumentException.class, () -> bookingService.bookTripForUser(1L, tripId, tomas));

        verifyNoInteractions(tripRepository, bookingRepository);
    }
}