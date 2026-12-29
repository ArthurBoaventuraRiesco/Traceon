package traceon.analyzer;

import org.springframework.stereotype.Component;

import traceon.model.LogEntry;
import traceon.model.LogErrorGroup;
import traceon.model.LogLevel;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.regex.Pattern;

@Component
public class LogAnalyzer {

    private static final Pattern WHITESPACE = Pattern.compile("\\h+");

    private static final Pattern LOG_LINE = Pattern.compile(
            "(?<timestamp>\\d{4}-\\d{2}-\\d{2} \\d{2}:\\d{2}:\\d{2})"
                    + "\\h+(?<level>[A-Z]+)\\h+(?<message>\\S.*)"
    );

    private static final DateTimeFormatter TIMESTAMP_FORMAT =
            DateTimeFormatter.ofPattern("uuuu-MM-dd HH:mm:ss")
                    .withResolverStyle(ResolverStyle.STRICT);

    public Optional<LogEntry> parseLine(String line) {
        if (line == null) {
            return Optional.empty();
        }

        var matcher = LOG_LINE.matcher(line.strip());
        if (!matcher.matches()) {
            return Optional.empty();
        }

        try {
            var timestamp = LocalDateTime.parse(
                    matcher.group("timestamp"), TIMESTAMP_FORMAT);
            var level = LogLevel.valueOf(matcher.group("level"));
            return Optional.of(new LogEntry(timestamp, level, matcher.group("message")));
        } catch (DateTimeParseException | IllegalArgumentException exception) {
            return Optional.empty();
        }
    }

    public List<LogEntry> parseLines(List<String> lines) {
        return lines.stream()
                .map(this::parseLine)
                .flatMap(Optional::stream)
                .toList();
    }

    public List<LogErrorGroup> groupErrors(List<LogEntry> entries) {
        var groups = new LinkedHashMap<String, LogErrorGroup>();
        for (var entry : entries) {
            if (entry.level() != LogLevel.ERROR) {
                continue;
            }

            var key = WHITESPACE.matcher(entry.message().strip()).replaceAll(" ")
                    .toLowerCase(Locale.ROOT);
            groups.compute(key, (message, group) -> group == null
                    ? new LogErrorGroup(entry.message(), 1)
                    : new LogErrorGroup(group.message(), group.count() + 1));
        }
        return groups.values().stream()
                .sorted(Comparator.comparingLong(LogErrorGroup::count).reversed())
                .toList();
    }
}
