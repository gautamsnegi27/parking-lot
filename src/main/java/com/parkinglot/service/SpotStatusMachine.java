package com.parkinglot.service;

import com.parkinglot.exception.InvalidStatusTransitionException;
import com.parkinglot.model.ParkingSpot;
import com.parkinglot.model.enums.SpotStatus;
import org.springframework.stereotype.Service;

/**
 * State Machine pattern — all SpotStatus transitions go through here.
 * Enforces valid transitions; throws on illegal ones.
 * Keeps transition logic out of the entity and separately testable.
 */
@Service
public class SpotStatusMachine {

    public void transition(ParkingSpot spot, SpotStatus targetStatus) {
        SpotStatus current = spot.getStatus();
        if (!current.canTransitionTo(targetStatus)) {
            throw new InvalidStatusTransitionException(
                    spot.getSpotId(), current, targetStatus);
        }
        spot.setStatus(targetStatus);
    }
}
