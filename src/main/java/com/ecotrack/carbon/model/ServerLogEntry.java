package com.ecotrack.carbon.model;

import java.time.LocalDateTime;
import java.util.Objects;

/**
 * Typed representation of a raw server log line used by EcoTrack ingestion.
 *
 * @param timestamp  timestamp extracted from the log line
 * @param serverName server identifier (for example {@code SRV-01})
 * @param cpuLoadPercent CPU load percentage in the range [0, 100]
 */
public record ServerLogEntry(LocalDateTime timestamp, String serverName, int cpuLoadPercent) {

    /**
     * Creates a validated server log entry.
     *
     * @throws IllegalArgumentException if the server name is blank or the CPU load is outside [0, 100]
     */
    public ServerLogEntry {
        Objects.requireNonNull(timestamp, "Timestamp must not be null");
        Objects.requireNonNull(serverName, "Server name must not be null");
        if (serverName.isBlank()) {
            throw new IllegalArgumentException("Server name must not be blank");
        }
        if (cpuLoadPercent < 0 || cpuLoadPercent > 100) {
            throw new IllegalArgumentException("CPU load percent must be between 0 and 100, got: " + cpuLoadPercent);
        }
    }
}
