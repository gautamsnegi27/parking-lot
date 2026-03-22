package com.parkinglot.service;

import com.parkinglot.model.enums.SpotType;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.Map;

/**
 * Flat hourly pricing — base implementation.
 * Minimum charge: 1 hour.
 */
@Component("flatHourlyPricing")
public class FlatHourlyPricingStrategy implements PricingStrategy {

    private static final Map<SpotType, BigDecimal> HOURLY_RATES = Map.of(
            SpotType.TWO_WHEELER, new BigDecimal("20"),
            SpotType.CAR,         new BigDecimal("50"),
            SpotType.HEAVY,       new BigDecimal("100")
    );

    @Override
    public BigDecimal calculate(SpotType spotType, Duration parkedDuration) {
        long hours = Math.max(1, (long) Math.ceil(parkedDuration.toMinutes() / 60.0));
        return HOURLY_RATES.get(spotType).multiply(BigDecimal.valueOf(hours));
    }
}
