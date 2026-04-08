package com.ecotrack.carbon.service;

import com.ecotrack.carbon.exception.InvalidServerLogFormatException;
import com.ecotrack.carbon.model.ServerLogEntry;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Unit tests for {@link ServerLogParser}.
 */
class ServerLogParserTest {

    private final ServerLogParser parser = new ServerLogParser();

    @Test
    void parseServerLog_shouldParseValidLogLine() {
        String log = "[2024-10-12T14:00:00] SRV-01 | CPU_Load: 45% | MEM: 12GB | User: admin";

        ServerLogEntry entry = parser.parseServerLog(log);

        assertEquals(LocalDateTime.of(2024, 10, 12, 14, 0, 0), entry.timestamp());
        assertEquals("SRV-01", entry.serverName());
        assertEquals(45, entry.cpuLoadPercent());
    }

    @Test
    void parseServerLog_shouldParseWithExtraSpaces() {
        String log = "   [2024-10-12T14:00:00]   SRV_02  |  CPU_Load: 0% | MEM: 4GB | User: ops   ";

        ServerLogEntry entry = parser.parseServerLog(log);

        assertEquals(LocalDateTime.of(2024, 10, 12, 14, 0, 0), entry.timestamp());
        assertEquals("SRV_02", entry.serverName());
        assertEquals(0, entry.cpuLoadPercent());
    }

    @Test
    void parseServerLog_shouldThrowWhenLogIsNull() {
        assertThrows(NullPointerException.class, () -> parser.parseServerLog(null));
    }

    @Test
    void parseServerLog_shouldThrowWhenLogIsBlank() {
        assertThrows(InvalidServerLogFormatException.class, () -> parser.parseServerLog("   "));
    }

    @Test
    void parseServerLog_shouldThrowWhenCpuLoadIsAbove100() {
        String log = "[2024-10-12T14:00:00] SRV-01 | CPU_Load: 145% | MEM: 12GB | User: admin";

        assertThrows(InvalidServerLogFormatException.class, () -> parser.parseServerLog(log));
    }

    @Test
    void parseServerLog_shouldThrowWhenCpuLoadIsNegative() {
        String log = "[2024-10-12T14:00:00] SRV-01 | CPU_Load: -1% | MEM: 12GB | User: admin";

        assertThrows(InvalidServerLogFormatException.class, () -> parser.parseServerLog(log));
    }

    @Test
    void parseServerLog_shouldParseWhenCpuLoadIsExactly100() {
        String log = "[2024-10-12T14:00:00] SRV-01 | CPU_Load: 100% | MEM: 12GB | User: admin";

        ServerLogEntry entry = parser.parseServerLog(log);

        assertEquals(LocalDateTime.of(2024, 10, 12, 14, 0, 0), entry.timestamp());
        assertEquals("SRV-01", entry.serverName());
        assertEquals(100, entry.cpuLoadPercent());
    }

    @Test
    void parseServerLog_shouldThrowWhenTimestampIsInvalid() {
        String log = "[2024-99-99T14:00:00] SRV-01 | CPU_Load: 45% | MEM: 12GB | User: admin";

        assertThrows(InvalidServerLogFormatException.class, () -> parser.parseServerLog(log));
    }

    @Test
    void parseServerLog_shouldThrowWhenTimestampUsesUtcZoneSuffix() {
        String log = "[2024-10-12T14:00:00Z] SRV-01 | CPU_Load: 45% | MEM: 12GB | User: admin";

        assertThrows(InvalidServerLogFormatException.class, () -> parser.parseServerLog(log));
    }

    @Test
    void parseServerLog_shouldThrowWhenTimestampUsesOffsetZoneSuffix() {
        String log = "[2024-10-12T14:00:00+02:00] SRV-01 | CPU_Load: 45% | MEM: 12GB | User: admin";

        assertThrows(InvalidServerLogFormatException.class, () -> parser.parseServerLog(log));
    }

    @Test
    void parseServerLog_shouldThrowWhenMandatoryPartIsMissing() {
        String log = "[2024-10-12T14:00:00] SRV-01 | MEM: 12GB | User: admin";

        assertThrows(InvalidServerLogFormatException.class, () -> parser.parseServerLog(log));
    }

    @Test
    void parseServerLog_shouldParseWhenServerNameUsesControlledVariants() {
        String log = "[2024-10-12T14:00:00] SRV_01-DB9 | CPU_Load: 33% | MEM: 16GB | User: admin";

        ServerLogEntry entry = parser.parseServerLog(log);

        assertEquals("SRV_01-DB9", entry.serverName());
        assertEquals(33, entry.cpuLoadPercent());
    }

    @Test
    void parseServerLog_shouldThrowWhenServerNameContainsUnsupportedCharacter() {
        String log = "[2024-10-12T14:00:00] SRV.01 | CPU_Load: 33% | MEM: 16GB | User: admin";

        assertThrows(InvalidServerLogFormatException.class, () -> parser.parseServerLog(log));
    }
}
