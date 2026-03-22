package com.parkinglot.model;

import com.parkinglot.model.enums.SpotType;
import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "vehicles", indexes = @Index(name = "idx_vehicle_plate", columnList = "licensePlate"))
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Vehicle {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String vehicleId;

    @Column(nullable = false, unique = true)
    private String licensePlate;

    /**
     * Vehicle type maps directly to spot type required.
     */
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private SpotType vehicleType;

    private String ownerName;
    private String ownerPhone;
}
