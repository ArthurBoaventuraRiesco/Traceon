package traceon.service;

import org.springframework.stereotype.Service;
import traceon.analyzer.LogAnalyzer;
import traceon.exception.InvalidLogFileException;
import traceon.model.LogEntry;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

@Service
public class LogFileService {

    private final LogAnalyzer analyzer;

    public LogFileService(LogAnalyzer analyzer) {
        this.analyzer = analyzer;
    }

    public List<LogEntry> analyze(Path path) throws IOException {
        var fileName = path.getFileName();
        validateFileName(fileName == null ? null : fileName.toString());
        try (var reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
            return analyzeLines(reader);
        }
    }

    /** Reads and closes the uploaded stream. */
    public List<LogEntry> analyze(String fileName, InputStream input) throws IOException {
        var decoder = StandardCharsets.UTF_8.newDecoder();
        try (var reader = new BufferedReader(new InputStreamReader(input, decoder))) {
            validateFileName(fileName);
            return analyzeLines(reader);
        }
    }

    private List<LogEntry> analyzeLines(BufferedReader reader) throws IOException {
        var lines = new ArrayList<String>();
        String line;
        while ((line = reader.readLine()) != null) {
            lines.add(line);
        }
        return analyzer.parseLines(lines);
    }

    private void validateFileName(String fileName) {
        var name = fileName == null ? "" : fileName.toLowerCase(Locale.ROOT);
        if (!name.endsWith(".log") && !name.endsWith(".txt")) {
            throw new InvalidLogFileException();
        }
    }
}
