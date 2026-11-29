package lt.cartogether.repository;

import lt.cartogether.model.Booking;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface BookingRepository extends JpaRepository<Booking, Long> {

    List<Booking> findByTenantId(Long tenantId);
    List<Booking> findByTenantIdAndUser_Id(Long tenantId, Long userId);
    Optional<Booking> findByIdAndTenantIdAndUser_Id(Long id, Long tenantId, Long userId);
    Optional<Booking> findByIdAndTenantId(Long id, Long tenantId);
    boolean existsByTrip_IdAndUser_IdAndCancelledFalse(Long tripId, Long userId);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("UPDATE Booking b SET b.cancelled = true " + "WHERE b.id = :bookingId AND b.tenantId = :tenantId " + "AND b.cancelled = false")
    int cancelBooking(@Param("bookingId") Long bookingId, @Param("tenantId") Long tenantId);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("UPDATE Booking b SET b.cancelled = true WHERE b.id = :bookingId AND b.tenantId = :tenantId AND b.user.id = :userId AND b.cancelled = false")
    int cancelBookingForUser(@Param("bookingId") Long bookingId, @Param("tenantId") Long tenantId, @Param("userId") Long userId);

    @Modifying
    @Query("UPDATE Booking b SET b.cancelled = true WHERE b.trip.id = :tripId AND b.cancelled = false")
    int cancelBookingsForTrip(@Param("tripId") Long tripId);
}
