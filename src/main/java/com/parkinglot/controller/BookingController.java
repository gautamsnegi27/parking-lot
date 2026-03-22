package com.parkinglot.controller;

import com.parkinglot.dto.BookingRequest;
import com.parkinglot.model.Booking;
import com.parkinglot.service.BookingService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * REST API — Pre-booking management.
 *
 * POST   /api/v1/bookings              — Create a pre-booking
 * DELETE /api/v1/bookings/{bookingId}  — Cancel a booking
 */
@RestController
@RequestMapping("/api/v1/bookings")
@RequiredArgsConstructor
public class BookingController {

    private final BookingService bookingService;

    /**
     * Create a pre-booking.
     *
     * Idempotent — pass X-Idempotency-Key header for safe client retries.
     *
     * Request:
     * {
     *   "licensePlate": "KA01AB1234",
     *   "lotId": "LOT_123",
     *   "gateId": "GATE_NORTH",
     *   "spotType": "CAR",
     *   "idempotencyKey": "client-uuid-xyz"   // optional
     * }
     *
     * Response 201:
     * {
     *   "bookingId": "BK_XYZ",
     *   "assignedSpot": { "spotId": "...", "spotNumber": "B12", "floor": 2 },
     *   "expiryTime": "2024-12-15T14:30:00",
     *   "status": "PENDING"
     * }
     */
    @PostMapping
    public ResponseEntity<Booking> createBooking(
            @Valid @RequestBody BookingRequest request,
            @RequestHeader(value = "X-Idempotency-Key", required = false) String idempotencyKey) {

        if (idempotencyKey != null) {
            request.setIdempotencyKey(idempotencyKey);
        }

        Booking booking = bookingService.createBooking(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(booking);
    }

    /**
     * Cancel a pre-booking — releases the reserved spot immediately.
     */
    @DeleteMapping("/{bookingId}")
    public ResponseEntity<Void> cancelBooking(@PathVariable String bookingId) {
        bookingService.cancelBooking(bookingId);
        return ResponseEntity.noContent().build();
    }
}
