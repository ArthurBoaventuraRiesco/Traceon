package traceon.exception;

public class InvalidLogFileException extends IllegalArgumentException {

    public InvalidLogFileException() {
        super("Expected a .log or .txt file");
    }
}
