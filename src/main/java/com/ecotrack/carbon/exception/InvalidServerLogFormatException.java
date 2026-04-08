package com.ecotrack.carbon.exception;

/**
 * Thrown when a raw server log line does not match the expected EcoTrack ingestion format.
 */
public class InvalidServerLogFormatException extends CarbonCalculationException {

    /**
     * Creates a new exception with the provided message.
     *
     * @param message detailed error message
     */
    public InvalidServerLogFormatException(String message) {
        super(message);
    }

    /**
     * Creates a new exception with the provided message and cause.
     *
     * @param message detailed error message
     * @param cause   underlying parsing cause
     */
    public InvalidServerLogFormatException(String message, Throwable cause) {
        super(message, cause);
    }
}
