package traceon.model;

public record LogStatistics(
        int totalLogs,
        int infoCount,
        int warnCount,
        int errorCount,
        int debugCount,
        double errorPercentage
) {
}
