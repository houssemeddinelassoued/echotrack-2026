package com.ecotrack.carbon.model;

import java.math.BigDecimal;
import java.util.Objects;

/**
 * Value Object representing an emission factor used to convert energy consumption (kWh)
 * into carbon equivalent (kgCO2e).
 *
 * <p>Immutable by design. The {@code value} represents kgCO2e per kWh for a given country
 * and energy source type.</p>
 *
 * @param value       the emission factor in kgCO2e/kWh, must be positive
 * @param countryCode ISO 3166-1 alpha-2 country code (e.g. "FR", "DE")
 * @param energySource description of the energy source (e.g. "GRID", "RENEWABLE", "FOSSIL")
 */
public record EmissionFactor(BigDecimal value, String countryCode, String energySource) {

    /**
     * Creates a validated {@code EmissionFactor}.
     *
     * @throws IllegalArgumentException if value is null or negative, or if countryCode is blank
     */
    public EmissionFactor {
        Objects.requireNonNull(value, "Emission factor value must not be null");
        Objects.requireNonNull(countryCode, "Country code must not be null");
        Objects.requireNonNull(energySource, "Energy source must not be null");
        if (value.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("Emission factor value must be >= 0, got: " + value);
        }
        if (countryCode.isBlank()) {
            throw new IllegalArgumentException("Country code must not be blank");
        }
        if (energySource.isBlank()) {
            throw new IllegalArgumentException("Energy source must not be blank");
        }
    }
}
