package com.parkinglot.model;

import com.parkinglot.model.enums.SpotType;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "waitlist_entries", indexes = {
    @Index(name = "idx_waitlist_lot_type", columnList = "lot_id, requestedType, enqueueTime")
})
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class WaitlistEntry {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String entryId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "vehicle_id", nullable = false)
    private Vehicle vehicle;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "lot_id", nullable = false)
    private ParkingLot lot;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private SpotType requestedType;

    @Column(nullable = false)
    private LocalDateTime enqueueTime;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    @Builder.Default
    private WaitlistStatus status = WaitlistStatus.WAITING;

    public enum WaitlistStatus { WAITING, NOTIFIED, EXPIRED }
}
