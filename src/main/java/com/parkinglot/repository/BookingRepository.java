package com.parkinglot.repository;

import com.parkinglot.model.Booking;
import com.parkinglot.model.enums.BookingStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface BookingRepository extends JpaRepository<Booking, String> {

    /**
     * Find active (PENDING) booking for a vehicle — used on gate arrival.
     */
    @Query("""
        SELECT b FROM Booking b
        JOIN FETCH b.assignedSpot
        WHERE b.vehicle.licensePlate = :licensePlate
          AND b.status = 'PENDING'
          AND b.expiryTime > :now
        ORDER BY b.bookingTime DESC
        LIMIT 1
        """)
    Optional<Booking> findActiveBookingByLicensePlate(
            @Param("licensePlate") String licensePlate,
            @Param("now") LocalDateTime now);

    /**
     * Find all expired bookings that haven't been processed yet.
     * Used by the expiry scheduled job.
     */
    @Query("""
        SELECT b FROM Booking b
        WHERE b.status = 'PENDING'
          AND b.expiryTime < :now
        """)
    List<Booking> findExpiredBookings(@Param("now") LocalDateTime now);

    Optional<Booking> findByIdempotencyKey(String idempotencyKey);
}
