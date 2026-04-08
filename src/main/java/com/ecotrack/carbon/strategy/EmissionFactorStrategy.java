package com.ecotrack.carbon.strategy;

import com.ecotrack.carbon.model.EmissionFactor;

/**
 * Strategy interface for resolving carbon emission factors.
 *
 * <p>Each implementation encapsulates the logic for a specific energy source type
 * (grid mix, renewable, fossil). The {@code CarbonCalculationEngine} depends on this
 * abstraction rather than concrete implementations, following the Dependency Inversion Principle.</p>
 *
 * <p><b>Extensibility:</b> To support a new energy source or calculation model,
 * implement this interface and register it in the {@code EmissionFactorStrategyFactory}.</p>
 */
public interface EmissionFactorStrategy {

    /**
     * Returns the emission factor for the given country code.
     *
     * @param countryCode ISO 3166-1 alpha-2 country code (e.g. "FR", "DE")
     * @return the emission factor in kgCO2e per kWh
     * @throws com.ecotrack.carbon.exception.MissingEmissionFactorException
     *         if no factor is available for the specified country
     */
    EmissionFactor getEmissionFactor(String countryCode);

    /**
     * Indicates whether this strategy can provide an emission factor for the given country.
     *
     * @param countryCode ISO 3166-1 alpha-2 country code
     * @return {@code true} if this strategy supports the country
     */
    boolean supports(String countryCode);

    /**
     * Returns a human-readable description of this strategy, suitable for audit and logging.
     *
     * @return strategy description
     */
    String getDescription();
}
