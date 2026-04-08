package com.ecotrack.carbon.strategy;

import com.ecotrack.carbon.exception.MissingEmissionFactorException;
import com.ecotrack.carbon.model.EmissionFactor;

import java.math.BigDecimal;
import java.util.Map;
import java.util.Objects;

/**
 * Emission factor strategy based on national electricity grid carbon intensity.
 *
 * <p>Provides country-specific emission factors reflecting the average carbon intensity
 * of the electricity grid. Factors are expressed in kgCO2e per kWh and sourced from
 * reference data (e.g. ADEME, IEA).</p>
 *
 * <p>An energy source multiplier adjusts the base factor:</p>
 * <ul>
 *   <li><b>FOSSIL</b> — multiplier of 1.2 (higher carbon intensity)</li>
 *   <li><b>RENEWABLE</b> — multiplier of 0.5 (lower carbon intensity)</li>
 *   <li><b>GRID</b> — multiplier of 1.0 (national average, default)</li>
 * </ul>
 */
public class GridEmissionFactorStrategy implements EmissionFactorStrategy {

    private static final String ENERGY_SOURCE = "GRID";

    /** Base emission factors by country in kgCO2e/kWh (grid average). */
    private static final Map<String, BigDecimal> BASE_FACTORS = Map.of(
            "FR", new BigDecimal("0.0569"),
            "DE", new BigDecimal("0.3850"),
            "UK", new BigDecimal("0.2330"),
            "PL", new BigDecimal("0.6530"),
            "ES", new BigDecimal("0.1520")
    );

    /** Multipliers by energy source type. */
    private static final Map<String, BigDecimal> ENERGY_SOURCE_MULTIPLIERS = Map.of(
            "GRID", BigDecimal.ONE,
            "FOSSIL", new BigDecimal("1.2"),
            "RENEWABLE", new BigDecimal("0.5")
    );

    private final String energySourceType;
    private final BigDecimal multiplier;

    /**
     * Creates a grid emission factor strategy for the specified energy source type.
     *
     * @param energySourceType energy source key: "GRID", "FOSSIL", or "RENEWABLE"
     * @throws IllegalArgumentException if the energy source type is unknown
     */
    public GridEmissionFactorStrategy(String energySourceType) {
        Objects.requireNonNull(energySourceType, "Energy source type must not be null");
        String normalized = energySourceType.toUpperCase();
        if (!ENERGY_SOURCE_MULTIPLIERS.containsKey(normalized)) {
            throw new IllegalArgumentException("Unknown energy source type: " + energySourceType
                    + ". Supported: " + ENERGY_SOURCE_MULTIPLIERS.keySet());
        }
        this.energySourceType = normalized;
        this.multiplier = ENERGY_SOURCE_MULTIPLIERS.get(normalized);
    }

    /**
     * Creates a grid emission factor strategy with default GRID multiplier (1.0).
     */
    public GridEmissionFactorStrategy() {
        this(ENERGY_SOURCE);
    }

    /** {@inheritDoc} */
    @Override
    public EmissionFactor getEmissionFactor(String countryCode) {
        Objects.requireNonNull(countryCode, "Country code must not be null");
        String normalized = countryCode.toUpperCase();
        BigDecimal baseFactor = BASE_FACTORS.get(normalized);
        if (baseFactor == null) {
            throw new MissingEmissionFactorException(countryCode);
        }
        BigDecimal adjustedFactor = baseFactor.multiply(multiplier);
        return new EmissionFactor(adjustedFactor, normalized, energySourceType);
    }

    /** {@inheritDoc} */
    @Override
    public boolean supports(String countryCode) {
        return countryCode != null && BASE_FACTORS.containsKey(countryCode.toUpperCase());
    }

    /** {@inheritDoc} */
    @Override
    public String getDescription() {
        return "Grid emission factor strategy [source=" + energySourceType
                + ", multiplier=" + multiplier + "]";
    }
}
