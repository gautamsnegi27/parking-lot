package com.parkinglot.model;

import com.parkinglot.model.enums.GateType;
import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "gates")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Gate {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String gateId;

    @Column(nullable = false)
    private String gateName; // e.g. "North Entry Gate"

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private GateType gateType;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "lot_id", nullable = false)
    private ParkingLot lot;
}
