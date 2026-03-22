package com.parkinglot.model.enums;

public enum SpotStatus {
    AVAILABLE, RESERVED, OCCUPIED, MAINTENANCE;

    public boolean canTransitionTo(SpotStatus next) {
        return switch (this) {
            case AVAILABLE    -> next == RESERVED || next == OCCUPIED;
            case RESERVED     -> next == OCCUPIED || next == AVAILABLE;
            case OCCUPIED     -> next == AVAILABLE;
            case MAINTENANCE  -> next == AVAILABLE;
        };
    }
}
