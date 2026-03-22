package com.parkinglot.model;

import com.parkinglot.model.enums.SpotStatus;
import com.parkinglot.model.enums.SpotType;
import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "parking_spots", indexes = {
    @Index(name = "idx_spot_status_type", columnList = "status, spotType"),
    @Index(name = "idx_spot_floor", columnList = "floor_id")
})
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class ParkingSpot {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String spotId;

    @Column(nullable = false)
    private String spotNumber; // e.g. "B12"

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private SpotType spotType;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    @Builder.Default
    private SpotStatus status = SpotStatus.AVAILABLE;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "floor_id", nullable = false)
    private Floor floor;

    /**
     * Optimistic locking — prevents concurrent double-assignments.
     * Any concurrent update will trigger OptimisticLockException.
     */
    @Version
    private Long version;
}
