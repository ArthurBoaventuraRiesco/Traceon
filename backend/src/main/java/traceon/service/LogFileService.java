package traceon.service;

import traceon.analyzer.LogAnalyzer;
import traceon.model.LogEntry;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;

public class LogFileService {

    private final LogAnalyzer analyzer;

    public LogFileService(LogAnalyzer analyzer) {
        this.analyzer = analyzer;
    }

    public List<LogEntry> analyze(Path path) throws IOException {
        var fileName = path.getFileName();
        if (fileName == null) {
            throw new IllegalArgumentException("Expected a .log or .txt file");
        }

        var name = fileName.toString().toLowerCase(Locale.ROOT);
        if (!name.endsWith(".log") && !name.endsWith(".txt")) {
            throw new IllegalArgumentException("Expected a .log or .txt file");
        }

        var lines = Files.readAllLines(path, StandardCharsets.UTF_8);
        return analyzer.parseLines(lines);
    }
}
