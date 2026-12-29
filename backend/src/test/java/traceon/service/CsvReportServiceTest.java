package traceon.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import traceon.model.LogEntry;
import traceon.model.LogLevel;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class CsvReportServiceTest {

    private static final String HEADER = "timestamp,level,message\r\n";
    private static final String ROW = "2026-12-01T08:00:00,ERROR,";
    private final CsvReportService reports = new CsvReportService();

    @Test
    void exportsHeaderWhenNoEntriesExist() {
        assertEquals(HEADER, new String(reports.export(List.of()), StandardCharsets.UTF_8));
    }

    @Test
    void preservesRecordOrderAndUtf8() {
        var entries = List.of(entry(LogLevel.ERROR, "Falha de conexão"), entry(LogLevel.INFO, "Started"));
        assertEquals(HEADER + ROW + "\"Falha de conexão\"\r\n"
                        + "2026-12-01T08:00:00,INFO,\"Started\"\r\n",
                new String(reports.export(entries), StandardCharsets.UTF_8));
    }

    @Test
    void escapesQuotesCommasAndEmbeddedLineBreaks() {
        assertEquals(HEADER + ROW + "\"Falha, \"\"conexão\"\"\r\nRetry\"\r\n",
                textFor("Falha, \"conexão\"\r\nRetry"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"=1+1", "+1", "-1", "@SUM(A1)", "  =1", "\tplain", "\rplain", "\nplain", "＝1", "\u00A0=1"})
    void prefixesPotentialSpreadsheetFormulas(String message) {
        assertEquals(HEADER + ROW + "\"'" + message + "\"\r\n", textFor(message));
    }

    @Test
    void leavesOrdinaryMessagesUnchanged() {
        assertEquals(HEADER + ROW + "\"Status = OK\"\r\n", textFor("Status = OK"));
    }

    private String textFor(String message) {
        return new String(reports.export(List.of(entry(LogLevel.ERROR, message))), StandardCharsets.UTF_8);
    }

    private LogEntry entry(LogLevel level, String message) {
        return new LogEntry(LocalDateTime.of(2026, 12, 1, 8, 0), level, message);
    }
}
