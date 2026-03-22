package com.parkinglot.service;

import com.parkinglot.dto.BookingRequest;
import com.parkinglot.event.ParkingEvents;
import com.parkinglot.exception.BookingException;
import com.parkinglot.exception.NoSpotAvailableException;
import com.parkinglot.exception.SpotUnavailableException;
import com.parkinglot.model.Booking;
import com.parkinglot.model.ParkingSpot;
import com.parkinglot.model.Vehicle;
import com.parkinglot.model.enums.BookingStatus;
import com.parkinglot.model.enums.SpotStatus;
import com.parkinglot.repository.BookingRepository;
import com.parkinglot.repository.ParkingSpotRepository;
import com.parkinglot.repository.VehicleRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.redisson.api.RLock;
import org.redisson.api.RedissonClient;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.concurrent.TimeUnit;

@Service
@Slf4j
@RequiredArgsConstructor
public class BookingService {

    private final ParkingSpotRepository spotRepo;
    private final BookingRepository bookingRepo;
    private final VehicleRepository vehicleRepo;
    private final SpotStatusMachine statusMachine;
    private final RedissonClient redissonClient;
    private final ApplicationEventPublisher eventPublisher;

    private static final int BOOKING_HOLD_MINUTES = 30;
    private static final long LOCK_WAIT_MS = 200;
    private static final long LOCK_LEASE_MS = 10_000;

    /**
     * Create a pre-booking for a vehicle.
     * Uses Redis distributed lock on the selected spot to prevent double-booking.
     * Idempotent — same idempotencyKey returns the existing booking.
     */
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public Booking createBooking(BookingRequest request) {

        // Idempotency check — safe client retry
        if (request.getIdempotencyKey() != null) {
            Optional<Booking> existing = bookingRepo.findByIdempotencyKey(request.getIdempotencyKey());
            if (existing.isPresent()) {
                log.info("Idempotent booking returned for key={}", request.getIdempotencyKey());
                return existing.get();
            }
        }

        Vehicle vehicle = vehicleRepo.findByLicensePlate(request.getLicensePlate())
                .orElseThrow(() -> new BookingException("Vehicle not registered: " + request.getLicensePlate()));

        // Find nearest available spot (no lock yet — optimistic first read)
        ParkingSpot spot = spotRepo.findAndLockNearestAvailable(
                request.getGateId(), request.getSpotType())
                .orElseThrow(() -> new NoSpotAvailableException(request.getLotId(), request.getSpotType()));

        // Acquire Redis distributed lock on this specific spot
        RLock lock = redissonClient.getLock("spot-lock:" + spot.getSpotId());
        boolean acquired;
        try {
            acquired = lock.tryLock(LOCK_WAIT_MS, LOCK_LEASE_MS, TimeUnit.MILLISECONDS);
            // Redisson watchdog auto-renews lease while JVM is alive
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new BookingException("Interrupted during lock acquisition");
        }

        if (!acquired) {
            throw new SpotUnavailableException(spot.getSpotId());
        }

        try {
            // Double-check inside lock — another thread may have taken it
            spot = spotRepo.findByIdWithLock(spot.getSpotId())
                    .orElseThrow(() -> new BookingException("Spot disappeared: " + spot.getSpotId()));

            if (spot.getStatus() != SpotStatus.AVAILABLE) {
                throw new SpotUnavailableException(spot.getSpotId());
            }

            // Transition spot → RESERVED
            statusMachine.transition(spot, SpotStatus.RESERVED);
            spotRepo.save(spot);

            // Create booking record
            Booking booking = Booking.builder()
                    .vehicle(vehicle)
                    .assignedSpot(spot)
                    .requestedType(request.getSpotType())
                    .bookingTime(LocalDateTime.now())
                    .expiryTime(LocalDateTime.now().plusMinutes(BOOKING_HOLD_MINUTES))
                    .status(BookingStatus.PENDING)
                    .idempotencyKey(request.getIdempotencyKey())
                    .build();

            bookingRepo.save(booking);

            // Event fires AFTER_COMMIT — listener sends confirmation SMS
            eventPublisher.publishEvent(new ParkingEvents.BookingCreatedEvent(this, booking));

            return booking;

        } finally {
            if (lock.isHeldByCurrentThread()) {
                lock.unlock();
            }
        }
    }

    /**
     * Cancel a booking — releases the reserved spot.
     */
    @Transactional
    public void cancelBooking(String bookingId) {
        Booking booking = bookingRepo.findById(bookingId)
                .orElseThrow(() -> new BookingException("Booking not found: " + bookingId));

        if (booking.getStatus() != BookingStatus.PENDING) {
            throw new BookingException("Cannot cancel booking in status: " + booking.getStatus());
        }

        ParkingSpot spot = spotRepo.findByIdWithLock(booking.getAssignedSpot().getSpotId())
                .orElseThrow();
        statusMachine.transition(spot, SpotStatus.AVAILABLE);
        spotRepo.save(spot);

        booking.setStatus(BookingStatus.CANCELLED);
        bookingRepo.save(booking);
    }
}
