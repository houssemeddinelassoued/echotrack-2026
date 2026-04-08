package com.ecotrack.carbon.exception;

/**
 * Base exception for all carbon calculation errors.
 *
 * <p>Subclasses represent specific failure scenarios within the carbon calculation engine.
 * All carbon exceptions carry a human-readable message suitable for API error responses.</p>
 */
public class CarbonCalculationException extends RuntimeException {

    /**
     * Constructs a new carbon calculation exception with the specified message.
     *
     * @param message detail message explaining the calculation failure
     */
    public CarbonCalculationException(String message) {
        super(message);
    }

    /**
     * Constructs a new carbon calculation exception with a message and cause.
     *
     * @param message detail message explaining the calculation failure
     * @param cause   the underlying cause
     */
    public CarbonCalculationException(String message, Throwable cause) {
        super(message, cause);
    }
}
