package traceon.exception;

public class AnalysisNotFoundException extends RuntimeException {

    public AnalysisNotFoundException() {
        super("Analysis history entry not found");
    }
}
