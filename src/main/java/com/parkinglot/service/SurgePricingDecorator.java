package com.parkinglot.service;

import com.parkinglot.model.enums.SpotType;

import java.math.BigDecimal;
import java.time.Duration;

/**
 * Decorator pattern — wraps any PricingStrategy and applies surge multiplier
 * when surge is active. Multiple decorators can be stacked:
 *   SurgePricingDecorator → WeekendDecorator → FlatHourlyPricingStrategy
 */
public class SurgePricingDecorator implements PricingStrategy {

    private final PricingStrategy wrapped;
    private final SurgeConfig surgeConfig;

    public SurgePricingDecorator(PricingStrategy wrapped, SurgeConfig surgeConfig) {
        this.wrapped = wrapped;
        this.surgeConfig = surgeConfig;
    }

    @Override
    public BigDecimal calculate(SpotType spotType, Duration parkedDuration) {
        BigDecimal base = wrapped.calculate(spotType, parkedDuration);
        if (surgeConfig.isSurgeActive()) {
            return base.multiply(surgeConfig.getMultiplier());
        }
        return base;
    }
}
