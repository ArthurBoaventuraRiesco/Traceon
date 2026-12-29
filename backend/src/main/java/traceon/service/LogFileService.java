package traceon.service;

import org.springframework.stereotype.Service;
import traceon.analyzer.LogAnalyzer;
import traceon.exception.InvalidLogFileException;
import traceon.exception.InvalidLogContentException;
import traceon.exception.LogFileTooLargeException;
import traceon.model.LogEntry;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.StringReader;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

@Service
public class LogFileService {

    private static final int MAX_FILE_BYTES = 1024 * 1024;
    private static final int MAX_LINE_LENGTH = 32 * 1024;
    private final LogAnalyzer analyzer;

    public LogFileService(LogAnalyzer analyzer) {
        this.analyzer = analyzer;
    }

    public List<LogEntry> analyze(Path path) throws IOException {
        var fileName = path.getFileName();
        String name = fileName == null ? null : fileName.toString();
        validateFileName(name);
        return analyze(name, Files.newInputStream(path));
    }

    /** Reads at most the size limit plus one byte and always closes the stream. */
    public List<LogEntry> analyze(String fileName, InputStream input) throws IOException {
        try (input) {
            validateFileName(fileName);
            byte[] bytes = input.readNBytes(MAX_FILE_BYTES + 1);
            if (bytes.length > MAX_FILE_BYTES) {
                throw new LogFileTooLargeException();
            }
            String text = StandardCharsets.UTF_8.newDecoder().decode(ByteBuffer.wrap(bytes)).toString();
            if (text.codePoints().anyMatch(LogFileService::isUnsupportedControl)) {
                throw new InvalidLogContentException();
            }
            try (var reader = new BufferedReader(new StringReader(text))) {
                var entries = new ArrayList<LogEntry>();
                String line;
                while ((line = reader.readLine()) != null) {
                    if (line.length() > MAX_LINE_LENGTH) {
                        throw new InvalidLogContentException();
                    }
                    analyzer.parseLine(line).ifPresent(entries::add);
                }
                return List.copyOf(entries);
            }
        }
    }

    private static boolean isUnsupportedControl(int cp) {
        return Character.isISOControl(cp) && cp != 9 && cp != 10 && cp != 13;
    }

    private void validateFileName(String fileName) {
        var name = fileName == null ? "" : fileName.toLowerCase(Locale.ROOT);
        if (name.contains("/") || name.contains("\\") || name.codePoints().anyMatch(Character::isISOControl)
                || (!name.endsWith(".log") && !name.endsWith(".txt"))) {
            throw new InvalidLogFileException();
        }
    }
}
