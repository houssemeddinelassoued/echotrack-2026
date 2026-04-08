package com.ecotrack.carbon.exception;

/**
 * Thrown when no emission factor is available for the requested country or energy source.
 *
 * <p>This typically occurs when the system is queried for a country that has not been
 * configured in the emission factor strategy registry.</p>
 */
public class MissingEmissionFactorException extends CarbonCalculationException {

    /**
     * Constructs a new exception for a missing emission factor.
     *
     * @param countryCode the ISO country code for which no factor was found
     */
    public MissingEmissionFactorException(String countryCode) {
        super("No emission factor configured for country: " + countryCode);
    }
}
