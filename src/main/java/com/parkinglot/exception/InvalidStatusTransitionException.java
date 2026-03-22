package com.parkinglot.exception;

import com.parkinglot.model.enums.SpotStatus;

public class InvalidStatusTransitionException extends RuntimeException {
    public InvalidStatusTransitionException(String spotId, SpotStatus from, SpotStatus to) {
        super(String.format("Invalid transition for spot %s: %s → %s", spotId, from, to));
    }
}
