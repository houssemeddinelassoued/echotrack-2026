package com.ecotrack.carbon.factory;

import com.ecotrack.carbon.strategy.DefaultEmissionFactorStrategy;
import com.ecotrack.carbon.strategy.EmissionFactorStrategy;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Factory that resolves the appropriate {@link EmissionFactorStrategy} for a given country.
 *
 * <p>Strategies are evaluated in registration order. The first strategy that
 * {@link EmissionFactorStrategy#supports(String) supports} the requested country is returned.
 * If no registered strategy supports the country, the fallback {@link DefaultEmissionFactorStrategy}
 * is used.</p>
 *
 * <p><b>Extensibility:</b> Register additional strategies via
 * {@link #registerStrategy(EmissionFactorStrategy)} without modifying existing code.</p>
 */
public class EmissionFactorStrategyFactory {

    private final List<EmissionFactorStrategy> strategies;
    private final EmissionFactorStrategy fallback;

    /**
     * Creates a factory with a default fallback strategy.
     */
    public EmissionFactorStrategyFactory() {
        this(new DefaultEmissionFactorStrategy());
    }

    /**
     * Creates a factory with the specified fallback strategy.
     *
     * @param fallback strategy used when no registered strategy supports the country
     */
    public EmissionFactorStrategyFactory(EmissionFactorStrategy fallback) {
        Objects.requireNonNull(fallback, "Fallback strategy must not be null");
        this.strategies = new ArrayList<>();
        this.fallback = fallback;
    }

    /**
     * Registers a new emission factor strategy.
     *
     * <p>Strategies are evaluated in the order they are registered.</p>
     *
     * @param strategy the strategy to register
     * @throws NullPointerException if strategy is null
     */
    public void registerStrategy(EmissionFactorStrategy strategy) {
        Objects.requireNonNull(strategy, "Strategy must not be null");
        strategies.add(strategy);
    }

    /**
     * Resolves the best emission factor strategy for the given country.
     *
     * <p>Returns the first registered strategy that supports the country,
     * or the fallback strategy if none matches.</p>
     *
     * @param countryCode ISO 3166-1 alpha-2 country code
     * @return the resolved strategy, never null
     */
    public EmissionFactorStrategy getStrategy(String countryCode) {
        Objects.requireNonNull(countryCode, "Country code must not be null");
        return strategies.stream()
                .filter(s -> s.supports(countryCode))
                .findFirst()
                .orElse(fallback);
    }
}
