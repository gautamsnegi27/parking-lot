package com.parkinglot.service;

import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Holds current surge multiplier. Thread-safe via AtomicReference.
 * Updated via admin API — no restart needed.
 */
@Component
public class SurgeConfig {

    private volatile boolean surgeActive = false;
    private final AtomicReference<BigDecimal> multiplier =
            new AtomicReference<>(new BigDecimal("1.5"));

    public boolean isSurgeActive() {
        return surgeActive;
    }

    public BigDecimal getMultiplier() {
        return multiplier.get();
    }

    public void activateSurge(BigDecimal multiplierValue) {
        this.multiplier.set(multiplierValue);
        this.surgeActive = true;
    }

    public void deactivateSurge() {
        this.surgeActive = false;
    }
}
