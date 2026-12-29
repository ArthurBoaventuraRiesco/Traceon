package traceon.controller;

import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import traceon.exception.AnalysisNotFoundException;
import traceon.model.LogAnalysisHistoryEntry;
import traceon.service.LogAnalysisHistoryService;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/logs/history")
public class LogHistoryController {

    private final LogAnalysisHistoryService history;

    public LogHistoryController(LogAnalysisHistoryService history) {
        this.history = history;
    }

    @GetMapping
    public ResponseEntity<List<LogAnalysisHistoryEntry>> findAll() {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(history.findAll());
    }

    @GetMapping("/{id}")
    public ResponseEntity<LogAnalysisHistoryEntry> findById(@PathVariable("id") UUID id) {
        return history.findById(id)
                .map(entry -> ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(entry))
                .orElseThrow(AnalysisNotFoundException::new);
    }
}
