package com.parkinglot.service;

import com.parkinglot.model.enums.SpotType;

import java.math.BigDecimal;
import java.time.Duration;

/**
 * Strategy pattern — pricing algorithm is interchangeable at runtime.
 */
public interface PricingStrategy {
    BigDecimal calculate(SpotType spotType, Duration parkedDuration);
}
