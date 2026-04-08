package com.ecotrack.carbon.exception;

/**
 * Thrown when consumption data fails validation before carbon calculation.
 *
 * <p>Examples: negative energy values, null asset references,
 * duplicate dates for a single asset, or tenant mismatch.</p>
 */
public class InvalidConsumptionDataException extends CarbonCalculationException {

    /**
     * Constructs a new exception for invalid consumption data.
     *
     * @param message detail message describing the validation failure
     */
    public InvalidConsumptionDataException(String message) {
        super(message);
    }
}
