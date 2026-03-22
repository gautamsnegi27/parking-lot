package com.parkinglot.model;

import com.parkinglot.model.enums.BookingStatus;
import com.parkinglot.model.enums.SpotType;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "bookings", indexes = {
    @Index(name = "idx_booking_vehicle", columnList = "vehicle_id"),
    @Index(name = "idx_booking_status_expiry", columnList = "status, expiryTime")
})
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Booking {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String bookingId;

    /**
     * Idempotency key — prevents duplicate bookings on client retry.
     */
    @Column(unique = true)
    private String idempotencyKey;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "vehicle_id", nullable = false)
    private Vehicle vehicle;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "spot_id", nullable = false)
    private ParkingSpot assignedSpot;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private SpotType requestedType;

    @Column(nullable = false)
    private LocalDateTime bookingTime;

    @Column(nullable = false)
    private LocalDateTime expiryTime;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    @Builder.Default
    private BookingStatus status = BookingStatus.PENDING;

    @Version
    private Long version;
}
