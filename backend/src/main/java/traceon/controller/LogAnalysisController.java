package traceon.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;
import traceon.model.LogEntry;
import traceon.model.LogLevel;
import traceon.service.LogFileService;

import java.io.IOException;
import java.nio.charset.CharacterCodingException;
import java.util.List;
import java.util.Locale;

@RestController
@RequestMapping("/api/logs")
public class LogAnalysisController {

    private final LogFileService logFiles;

    public LogAnalysisController(LogFileService logFiles) {
        this.logFiles = logFiles;
    }

    @PostMapping(path = "/analyze", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public List<LogEntry> analyze(
            @RequestParam("file") MultipartFile file,
            @RequestParam(name = "level", required = false) LogLevel level,
            @RequestParam(name = "keyword", defaultValue = "") String keyword) throws IOException {
        try {
            var entries = logFiles.analyze(file.getOriginalFilename(), file.getInputStream());
            var searchTerm = keyword.strip().toLowerCase(Locale.ROOT);
            if (level == null && searchTerm.isEmpty()) {
                return entries;
            }

            return entries.stream()
                    .filter(entry -> level == null || entry.level() == level)
                    .filter(entry -> searchTerm.isEmpty()
                            || entry.message().toLowerCase(Locale.ROOT).contains(searchTerm))
                    .toList();
        } catch (IllegalArgumentException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, exception.getMessage(), exception);
        } catch (CharacterCodingException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Expected a UTF-8 file", exception);
        }
    }
}
