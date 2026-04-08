package com.ecotrack.carbon.service;

import com.ecotrack.carbon.exception.InvalidServerLogFormatException;
import com.ecotrack.carbon.model.ServerLogEntry;

import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Parses raw server logs received from EcoTrack client infrastructure.
 *
 * <p>Expected format:</p>
 * <pre>
 * [2024-10-12T14:00:00] SRV-01 | CPU_Load: 45% | MEM: 12GB | User: admin
 * </pre>
 */
public class ServerLogParser {

    /**
     * Regex used to extract the timestamp, server name and numeric CPU load.
     *
     * <p>Named groups:</p>
     * <ul>
     *   <li>{@code timestamp}</li>
     *   <li>{@code serverName}</li>
     *   <li>{@code cpuLoad}</li>
     * </ul>
     */
    public static final Pattern SERVER_LOG_PATTERN = Pattern.compile(
            "^\\[(?<timestamp>\\d{4}-\\d{2}-\\d{2}T\\d{2}:\\d{2}:\\d{2})]\\s+"
                    + "(?<serverName>[A-Za-z0-9_-]+)\\s*\\|\\s*"
                    + "CPU_Load:\\s*(?<cpuLoad>\\d{1,3})%\\s*\\|\\s*"
                    + "MEM:\\s*[^|]+\\|\\s*"
                    + "User:\\s*.+$"
    );

    /**
     * Parses a raw server log line into a typed {@link ServerLogEntry}.
     *
     * @param logString raw log line to parse
     * @return parsed and validated server log entry
     * @throws InvalidServerLogFormatException if the log line is null, blank, malformed,
     *         contains an invalid timestamp or an invalid CPU load value
     */
    public ServerLogEntry parseServerLog(String logString) {
        Objects.requireNonNull(logString, "Log string must not be null");
        String normalizedLog = logString.trim();
        if (normalizedLog.isEmpty()) {
            throw new InvalidServerLogFormatException("Server log line must not be blank");
        }

        Matcher matcher = SERVER_LOG_PATTERN.matcher(normalizedLog);
        if (!matcher.matches()) {
            throw new InvalidServerLogFormatException(
                    "Malformed server log line. Expected format: [timestamp] SERVER | CPU_Load: NN% | MEM: value | User: value");
        }

        try {
            LocalDateTime timestamp = LocalDateTime.parse(matcher.group("timestamp"));
            String serverName = matcher.group("serverName");
            int cpuLoadPercent = Integer.parseInt(matcher.group("cpuLoad"));

            if (cpuLoadPercent < 0 || cpuLoadPercent > 100) {
                throw new InvalidServerLogFormatException(
                        "CPU load percent must be between 0 and 100, got: " + cpuLoadPercent);
            }

            return new ServerLogEntry(timestamp, serverName, cpuLoadPercent);
        } catch (DateTimeParseException | NumberFormatException exception) {
            throw new InvalidServerLogFormatException(
                    "Unable to parse server log line: " + normalizedLog,
                    exception
            );
        }
    }
}
