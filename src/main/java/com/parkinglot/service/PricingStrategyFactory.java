package com.parkinglot.service;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;

/**
 * Factory pattern — builds the pricing strategy chain at runtime.
 * Wraps the base flat strategy in a SurgePricingDecorator.
 * Additional decorators (weekend, loyalty) can be stacked here.
 */
@Component
public class PricingStrategyFactory {

    private final PricingStrategy baseStrategy;
    private final SurgeConfig surgeConfig;

    public PricingStrategyFactory(
            @Qualifier("flatHourlyPricing") PricingStrategy baseStrategy,
            SurgeConfig surgeConfig) {
        this.baseStrategy = baseStrategy;
        this.surgeConfig = surgeConfig;
    }

    public PricingStrategy getStrategy() {
        return new SurgePricingDecorator(baseStrategy, surgeConfig);
    }
}
