package com.parkinglot.exception;

import com.parkinglot.model.enums.SpotType;

public class NoSpotAvailableException extends RuntimeException {
    public NoSpotAvailableException(String lotId, SpotType type) {
        super("No available " + type + " spot in lot: " + lotId);
    }
    public NoSpotAvailableException(String message) {
        super(message);
    }
}
