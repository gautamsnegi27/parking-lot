package com.parkinglot.dto;

import com.parkinglot.model.enums.SpotType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class BookingRequest {
    @NotBlank private String licensePlate;
    @NotBlank private String lotId;
    @NotBlank private String gateId;
    @NotNull  private SpotType spotType;
    private String idempotencyKey; // optional — for safe client retries
}
