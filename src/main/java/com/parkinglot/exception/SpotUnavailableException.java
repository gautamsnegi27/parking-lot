package com.parkinglot.exception;

public class SpotUnavailableException extends RuntimeException {
    public SpotUnavailableException(String spotId) {
        super("Spot is not available: " + spotId);
    }
}
