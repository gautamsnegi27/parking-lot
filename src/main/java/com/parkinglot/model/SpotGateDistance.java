package com.parkinglot.model;

import jakarta.persistence.*;
import lombok.*;

/**
 * Normalised gate-to-spot distance mapping.
 * A spot can have different distances from different gates.
 * Pre-computed on lot configuration; rebuilt when layout changes.
 */
@Entity
@Table(name = "spot_gate_distances",
       uniqueConstraints = @UniqueConstraint(columnNames = {"spot_id", "gate_id"}),
       indexes = @Index(name = "idx_sgd_gate_dist", columnList = "gate_id, distance"))
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class SpotGateDistance {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "spot_id", nullable = false)
    private ParkingSpot spot;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "gate_id", nullable = false)
    private Gate gate;

    @Column(nullable = false)
    private int distance; // abstract unit — lower = closer to gate
}
