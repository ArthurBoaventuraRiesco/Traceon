package traceon.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;
import traceon.analyzer.LogAnalyzer;
import traceon.model.LogEntry;
import traceon.model.LogErrorGroup;
import traceon.model.LogLevel;
import traceon.model.LogStatistics;
import traceon.service.LogFileService;

import java.io.IOException;
import java.nio.charset.CharacterCodingException;
import java.util.List;
import java.util.Locale;

@RestController
@RequestMapping("/api/logs")
public class LogAnalysisController {

    private final LogFileService logFiles;

    private final LogAnalyzer analyzer;

    public LogAnalysisController(LogFileService logFiles, LogAnalyzer analyzer) {
        this.logFiles = logFiles;
        this.analyzer = analyzer;
    }

    @PostMapping(path = "/analyze", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public List<LogEntry> analyze(
            @RequestParam("file") MultipartFile file,
            @RequestParam(name = "level", required = false) LogLevel level,
            @RequestParam(name = "keyword", defaultValue = "") String keyword) throws IOException {
        var entries = readEntries(file);
        var searchTerm = keyword.strip().toLowerCase(Locale.ROOT);
        if (level == null && searchTerm.isEmpty()) {
            return entries;
        }

        return entries.stream()
                .filter(entry -> level == null || entry.level() == level)
                .filter(entry -> searchTerm.isEmpty()
                        || entry.message().toLowerCase(Locale.ROOT).contains(searchTerm))
                .toList();
    }

    @PostMapping(path = "/analyze/error-groups", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public List<LogErrorGroup> groupErrors(@RequestParam("file") MultipartFile file) throws IOException {
        return analyzer.groupErrors(readEntries(file));
    }

    @PostMapping(path = "/analyze/statistics", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public LogStatistics statistics(@RequestParam("file") MultipartFile file) throws IOException {
        return analyzer.calculateStatistics(readEntries(file));
    }

    private List<LogEntry> readEntries(MultipartFile file) throws IOException {
        try {
            return logFiles.analyze(file.getOriginalFilename(), file.getInputStream());
        } catch (IllegalArgumentException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, exception.getMessage(), exception);
        } catch (CharacterCodingException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Expected a UTF-8 file", exception);
        }
    }
}
