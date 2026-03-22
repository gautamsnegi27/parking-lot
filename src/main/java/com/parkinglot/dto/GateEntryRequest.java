package com.parkinglot.dto;

import com.parkinglot.model.enums.SpotType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class GateEntryRequest {
    @NotBlank private String licensePlate;
    @NotNull  private SpotType vehicleType;
    @NotBlank private String gateId;
}
