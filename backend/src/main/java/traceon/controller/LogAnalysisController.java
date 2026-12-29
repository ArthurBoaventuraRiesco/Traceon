package traceon.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import traceon.dto.ApiError;

import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import traceon.analyzer.LogAnalyzer;
import traceon.model.AnalysisOperation;
import traceon.model.LogEntry;
import traceon.model.LogErrorGroup;
import traceon.model.LogLevel;
import traceon.model.LogStatistics;
import traceon.service.CsvReportService;
import traceon.service.LogAnalysisHistoryService;
import traceon.service.LogFileService;

import java.io.IOException;
import java.util.List;
import java.util.Locale;

@Tag(name = "Log analysis")
@RestController
@RequestMapping("/api/logs")
public class LogAnalysisController {

    private final LogFileService logFiles;

    private final LogAnalyzer analyzer;

    private final CsvReportService csvReports;

    private final LogAnalysisHistoryService history;

    public LogAnalysisController(LogFileService logFiles, LogAnalyzer analyzer,
                                 CsvReportService csvReports, LogAnalysisHistoryService history) {
        this.logFiles = logFiles;
        this.analyzer = analyzer;
        this.csvReports = csvReports;
        this.history = history;
    }

    @Operation(summary = "Analyze log entries", description = "Upload a UTF-8 .log or .txt file (up to 1 MB) and optionally filter by level and keyword.")
    @ApiResponse(responseCode = "200", description = "Successful response")
    @ApiResponse(responseCode = "400", description = "Invalid file or filter",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class)))
    @ApiResponse(responseCode = "413", description = "File or request too large",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class)))
    @ApiResponse(responseCode = "415", description = "Unsupported media type",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class)))
    @ApiResponse(responseCode = "500", description = "Internal server error",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class)))
    @PostMapping(path = "/analyze", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public List<LogEntry> analyze(
            @RequestParam("file") MultipartFile file,
            @RequestParam(name = "level", required = false) LogLevel level,
            @RequestParam(name = "keyword", defaultValue = "") String keyword) throws IOException {
        var entries = readEntries(file);
        var filtered = filterEntries(entries, level, keyword);
        history.record(AnalysisOperation.RECORDS, analyzer.calculateStatistics(entries));
        return filtered;
    }

    @Operation(summary = "Export CSV report", description = "Export matching log entries as UTF-8 CSV. File limit: 1 MB.")
    @ApiResponse(responseCode = "200", description = "CSV report",
            content = @Content(mediaType = "text/csv", schema = @Schema(type = "string", format = "binary")))
    @ApiResponse(responseCode = "400", description = "Invalid file or filter",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class)))
    @ApiResponse(responseCode = "413", description = "File or request too large",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class)))
    @ApiResponse(responseCode = "415", description = "Unsupported media type",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class)))
    @ApiResponse(responseCode = "500", description = "Internal server error",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class)))
    @PostMapping(path = "/analyze/export/csv", consumes = MediaType.MULTIPART_FORM_DATA_VALUE,
            produces = "text/csv")
    public ResponseEntity<byte[]> exportCsv(
            @RequestParam("file") MultipartFile file,
            @RequestParam(name = "level", required = false) LogLevel level,
            @RequestParam(name = "keyword", defaultValue = "") String keyword) throws IOException {
        var entries = readEntries(file);
        var csv = csvReports.export(filterEntries(entries, level, keyword));
        history.record(AnalysisOperation.CSV_EXPORT, analyzer.calculateStatistics(entries));
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType("text/csv;charset=UTF-8"))
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=traceon-report.csv")
                .header(HttpHeaders.CACHE_CONTROL, "no-store")
                .body(csv);
    }

    private List<LogEntry> filterEntries(List<LogEntry> entries, LogLevel level, String keyword) {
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

    @Operation(summary = "Group errors", description = "Group similar errors from a UTF-8 .log or .txt file (up to 1 MB).")
    @ApiResponse(responseCode = "200", description = "Successful response")
    @ApiResponse(responseCode = "400", description = "Invalid file or filter",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class)))
    @ApiResponse(responseCode = "413", description = "File or request too large",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class)))
    @ApiResponse(responseCode = "415", description = "Unsupported media type",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class)))
    @ApiResponse(responseCode = "500", description = "Internal server error",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class)))
    @PostMapping(path = "/analyze/error-groups", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public List<LogErrorGroup> groupErrors(@RequestParam("file") MultipartFile file) throws IOException {
        var entries = readEntries(file);
        var groups = analyzer.groupErrors(entries);
        history.record(AnalysisOperation.ERROR_GROUPS, analyzer.calculateStatistics(entries));
        return groups;
    }

    @Operation(summary = "Calculate statistics", description = "Count log occurrences by level from a UTF-8 .log or .txt file (up to 1 MB).")
    @ApiResponse(responseCode = "200", description = "Successful response")
    @ApiResponse(responseCode = "400", description = "Invalid file or filter",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class)))
    @ApiResponse(responseCode = "413", description = "File or request too large",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class)))
    @ApiResponse(responseCode = "415", description = "Unsupported media type",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class)))
    @ApiResponse(responseCode = "500", description = "Internal server error",
            content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class)))
    @PostMapping(path = "/analyze/statistics", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public LogStatistics statistics(@RequestParam("file") MultipartFile file) throws IOException {
        var statistics = analyzer.calculateStatistics(readEntries(file));
        history.record(AnalysisOperation.STATISTICS, statistics);
        return statistics;
    }

    private List<LogEntry> readEntries(MultipartFile file) throws IOException {
        return logFiles.analyze(file.getOriginalFilename(), file.getInputStream());
    }
}
