package traceon.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import traceon.dto.ApiError;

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

@Tag(name = "Analysis history")
@RestController
@RequestMapping("/api/logs/history")
public class LogHistoryController {

    private final LogAnalysisHistoryService history;

    public LogHistoryController(LogAnalysisHistoryService history) {
        this.history = history;
    }

    @Operation(summary = "List analyses", description = "List analyses from newest to oldest.")
    @ApiResponse(responseCode = "200", description = "Successful response")
    @ApiResponse(responseCode = "500", description = "Internal server error",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class)))
    @GetMapping
    public ResponseEntity<List<LogAnalysisHistoryEntry>> findAll() {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(history.findAll());
    }

    @Operation(summary = "Find analysis by UUID", description = "Return the analysis matching the UUID.")
    @ApiResponse(responseCode = "200", description = "Successful response")
    @ApiResponse(responseCode = "400", description = "Invalid UUID",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class)))
    @ApiResponse(responseCode = "404", description = "Analysis not found",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class)))
    @ApiResponse(responseCode = "500", description = "Internal server error",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class)))
    @GetMapping("/{id}")
    public ResponseEntity<LogAnalysisHistoryEntry> findById(@PathVariable("id") UUID id) {
        return history.findById(id)
                .map(entry -> ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(entry))
                .orElseThrow(AnalysisNotFoundException::new);
    }
}
