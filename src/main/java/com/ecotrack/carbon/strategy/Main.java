package com.ecotrack.carbon.strategy;

import com.ecotrack.carbon.exception.InvalidConsumptionDataException;
import com.ecotrack.carbon.factory.EmissionFactorStrategyFactory;
import com.ecotrack.carbon.model.EmissionFactor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;

/**
 * Demonstration entry point for the EcoTrack carbon calculation engine.
 */
public class Main {

    /** Logger instance for this class. */
    private static final Logger LOGGER = LoggerFactory.getLogger(Main.class);

    /** Correction factor applied to the distance-based carbon formula. */
    private static final BigDecimal CORRECTION_FACTOR = new BigDecimal("3");

    /** Upper bound for a plausible emission factor (kgCO2e/km). */
    private static final BigDecimal MAX_EMISSION_FACTOR = new BigDecimal("100");

    /**
     * Demonstrates the emission factor strategy resolution for a given country.
     *
     * @param args command-line arguments (unused)
     */
    public static void main(String[] args) {
        EmissionFactorStrategyFactory factory = new EmissionFactorStrategyFactory();
        factory.registerStrategy(new GridEmissionFactorStrategy());

        String countryCode = "FR";
        try {
            EmissionFactorStrategy strategy = factory.getStrategy(countryCode);
            EmissionFactor factor = strategy.getEmissionFactor(countryCode);
            
            LOGGER.info("Emission factor resolved successfully for country code: {} (value: {}, source: {})",
                    countryCode, factor.value(), factor.energySource());
        } catch (com.ecotrack.carbon.exception.MissingEmissionFactorException e) {
            LOGGER.error("Failed to resolve emission factor for country: {}", countryCode, e);
        } catch (Exception e) {
            LOGGER.error("Unexpected error during emission factor resolution", e);
        }
    }

    /**
     * Validates that an email address belongs to the specified domain.
     *
     * @param email  the email address to validate, must not be null
     * @param domain the expected domain (e.g. "ecotrack.com"), must not be null
     * @return {@code true} if the email matches the domain and has a valid format
     * @throws NullPointerException if email or domain is null
     */
    public boolean validateEmail(String email, String domain) {
        Objects.requireNonNull(email, "Email must not be null");
        Objects.requireNonNull(domain, "Domain must not be null");
        String emailRegex = "^[A-Za-z0-9._%+-]+@(.+)$";
        if (!email.endsWith("@" + domain)) {
            return false;
        }
        return email.matches(emailRegex);
    }

    /**
     * Computes carbon emissions based on distance and an emission factor.
     *
     * <p>Formula: {@code distance × 3 × emissionFactor}</p>
     *
     * @param distance       distance in km, must be non-negative
     * @param emissionFactor emission factor in kgCO2e/km, must be between 0 and 100
     * @return carbon emissions in kgCO2e, rounded to 2 decimal places
     * @throws InvalidConsumptionDataException if distance is negative,
     *         emission factor is negative, or emission factor exceeds 100
     */
    public BigDecimal calculFormule(BigDecimal distance, BigDecimal emissionFactor) {
        Objects.requireNonNull(distance, "Distance must not be null");
        Objects.requireNonNull(emissionFactor, "Emission factor must not be null");

        if (distance.compareTo(BigDecimal.ZERO) < 0) {
            throw new InvalidConsumptionDataException("Distance must be non-negative, got: " + distance);
        }
        if (emissionFactor.compareTo(BigDecimal.ZERO) < 0) {
            throw new InvalidConsumptionDataException("Emission factor must be non-negative, got: " + emissionFactor);
        }
        if (emissionFactor.compareTo(MAX_EMISSION_FACTOR) > 0) {
            throw new InvalidConsumptionDataException("Emission factor seems unreasonably high: " + emissionFactor);
        }

        return distance
                .multiply(CORRECTION_FACTOR)
                .multiply(emissionFactor)
                .setScale(2, RoundingMode.HALF_UP);
    }
}
