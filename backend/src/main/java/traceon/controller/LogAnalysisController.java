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
            @RequestParam(name = "level", required = false) LogLevel level) throws IOException {
        try {
            var entries = logFiles.analyze(file.getOriginalFilename(), file.getInputStream());
            if (level == null) {
                return entries;
            }

            return entries.stream()
                    .filter(entry -> entry.level() == level)
                    .toList();
        } catch (IllegalArgumentException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, exception.getMessage(), exception);
        } catch (CharacterCodingException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Expected a UTF-8 file", exception);
        }
    }
}
