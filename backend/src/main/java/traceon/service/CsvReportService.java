package traceon.service;

import org.springframework.stereotype.Service;
import traceon.model.LogEntry;

import java.nio.charset.StandardCharsets;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Service
public class CsvReportService {

    public byte[] export(List<LogEntry> entries) {
        var csv = new StringBuilder("timestamp,level,message\r\n");
        for (var entry : entries) {
            csv.append(entry.timestamp().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME))
                    .append(',').append(entry.level())
                    .append(',').append(escapeMessage(entry.message()))
                    .append("\r\n");
        }
        return csv.toString().getBytes(StandardCharsets.UTF_8);
    }

    private String escapeMessage(String message) {
        // Quote each message and neutralize common spreadsheet formula prefixes.
        int firstVisible = message.codePoints()
                .filter(cp -> !Character.isWhitespace(cp) && !Character.isSpaceChar(cp)
                        && !Character.isISOControl(cp) && Character.getType(cp) != Character.FORMAT)
                .findFirst().orElse(-1);
        boolean dangerousPrefix = "=+-@＝＋－＠".indexOf(firstVisible) >= 0
                || message.startsWith("\t") || message.startsWith("\r") || message.startsWith("\n");
        String safeMessage = dangerousPrefix ? "'" + message : message;
        return "\"" + safeMessage.replace("\"", "\"\"") + "\"";
    }
}
