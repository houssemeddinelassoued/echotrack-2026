package com.ecotrack.carbon.strategy;

import com.ecotrack.carbon.model.EmissionFactor;

import java.math.BigDecimal;
import java.util.Objects;

/**
 * Default fallback emission factor strategy used when no country-specific strategy is available.
 *
 * <p>Returns a configurable default emission factor for any country. This strategy acts as a
 * safety net in the factory resolution chain. It should only be used temporarily until proper
 * country data is configured.</p>
 */
public class DefaultEmissionFactorStrategy implements EmissionFactorStrategy {

    /** World average grid emission factor in kgCO2e/kWh (IEA 2023 estimate). */
    private static final BigDecimal DEFAULT_FACTOR = new BigDecimal("0.4360");

    private final BigDecimal defaultFactor;

    /**
     * Creates a default strategy with the world average emission factor.
     */
    public DefaultEmissionFactorStrategy() {
        this(DEFAULT_FACTOR);
    }

    /**
     * Creates a default strategy with a custom fallback emission factor.
     *
     * @param defaultFactor the fallback emission factor in kgCO2e/kWh
     * @throws IllegalArgumentException if the factor is null or negative
     */
    public DefaultEmissionFactorStrategy(BigDecimal defaultFactor) {
        Objects.requireNonNull(defaultFactor, "Default emission factor must not be null");
        if (defaultFactor.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("Default emission factor must be >= 0");
        }
        this.defaultFactor = defaultFactor;
    }

    /** {@inheritDoc} */
    @Override
    public EmissionFactor getEmissionFactor(String countryCode) {
        Objects.requireNonNull(countryCode, "Country code must not be null");
        return new EmissionFactor(defaultFactor, countryCode.toUpperCase(), "DEFAULT");
    }

    /** {@inheritDoc} */
    @Override
    public boolean supports(String countryCode) {
        return true;
    }

    /** {@inheritDoc} */
    @Override
    public String getDescription() {
        return "Default fallback emission factor strategy [factor=" + defaultFactor + " kgCO2e/kWh]";
    }
}
