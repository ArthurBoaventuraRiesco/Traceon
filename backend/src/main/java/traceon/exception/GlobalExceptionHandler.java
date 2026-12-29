package traceon.exception;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.TypeMismatchException;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.ServletWebRequest;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MultipartException;
import org.springframework.web.multipart.support.MissingServletRequestPartException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;
import traceon.dto.ApiError;

import java.nio.charset.CharacterCodingException;
import java.time.Instant;

@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

    private static final Logger LOGGER = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(InvalidLogFileException.class)
    public ResponseEntity<ApiError> invalidFile(InvalidLogFileException exception, WebRequest request) {
        return respond(HttpStatus.BAD_REQUEST, "INVALID_FILE_TYPE", "Expected a .log or .txt file.", request);
    }

    @ExceptionHandler(InvalidLogContentException.class)
    public ResponseEntity<ApiError> invalidContent(InvalidLogContentException exception, WebRequest request) {
        return respond(HttpStatus.BAD_REQUEST, "INVALID_LOG_CONTENT",
                "Expected plain UTF-8 text with lines up to 32768 characters.", request);
    }

    @ExceptionHandler(LogFileTooLargeException.class)
    public ResponseEntity<ApiError> fileTooLarge(LogFileTooLargeException exception, WebRequest request) {
        return respond(HttpStatus.PAYLOAD_TOO_LARGE, "FILE_TOO_LARGE",
                "Upload exceeds the allowed file size.", request);
    }

    @ExceptionHandler(CharacterCodingException.class)
    public ResponseEntity<ApiError> invalidEncoding(CharacterCodingException exception, WebRequest request) {
        return respond(HttpStatus.BAD_REQUEST, "INVALID_ENCODING", "Expected a UTF-8 file.", request);
    }

    @ExceptionHandler(AnalysisNotFoundException.class)
    public ResponseEntity<ApiError> analysisNotFound(AnalysisNotFoundException exception, WebRequest request) {
        return respond(HttpStatus.NOT_FOUND, "ANALYSIS_NOT_FOUND", "Analysis history entry not found.", request);
    }

    @ExceptionHandler(MultipartException.class)
    public ResponseEntity<ApiError> invalidMultipart(MultipartException exception, WebRequest request) {
        return respond(HttpStatus.BAD_REQUEST, "INVALID_MULTIPART", "Expected a valid multipart request.", request);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiError> unexpected(Exception exception, WebRequest request) {
        logUnexpected(exception);
        return respond(HttpStatus.INTERNAL_SERVER_ERROR, "INTERNAL_ERROR", "An unexpected error occurred.", request);
    }

    @Override
    protected ResponseEntity<Object> handleExceptionInternal(Exception exception, Object body, HttpHeaders headers,
                                                             HttpStatusCode status, WebRequest request) {
        var error = frameworkError(exception, status, request);
        var responseHeaders = new HttpHeaders();
        responseHeaders.addAll(headers);
        responseHeaders.setContentType(MediaType.APPLICATION_JSON);
        responseHeaders.setCacheControl(CacheControl.noStore());
        return super.handleExceptionInternal(exception, error, responseHeaders, status, request);
    }

    private ApiError frameworkError(Exception exception, HttpStatusCode status, WebRequest request) {
        if (status.is5xxServerError()) {
            logUnexpected(exception);
            return error(status, "INTERNAL_ERROR", "An unexpected error occurred.", request);
        }
        if (status.value() == 413) {
            return error(status, "FILE_TOO_LARGE", "Upload exceeds the allowed file or request size.", request);
        }
        if (exception instanceof MissingServletRequestPartException) {
            return error(status, "MISSING_FILE", "The multipart file field is required.", request);
        }
        if (exception instanceof MissingServletRequestParameterException) {
            return error(status, "MISSING_PARAMETER", "A required request parameter is missing.", request);
        }
        if (exception instanceof TypeMismatchException) {
            String message = "Invalid request parameter.";
            if (exception instanceof MethodArgumentTypeMismatchException mismatch) {
                message = switch (mismatch.getName()) {
                    case "level" -> "The level must be DEBUG, INFO, WARN or ERROR.";
                    case "id" -> "Expected a valid UUID.";
                    default -> message;
                };
            }
            return error(status, "INVALID_PARAMETER", message, request);
        }
        return switch (status.value()) {
            case 400 -> error(status, "BAD_REQUEST", "Invalid request.", request);
            case 404 -> error(status, "NOT_FOUND", "Resource not found.", request);
            case 405 -> error(status, "METHOD_NOT_ALLOWED", "HTTP method not allowed.", request);
            case 406 -> error(status, "NOT_ACCEPTABLE", "Requested response format is not supported.", request);
            case 415 -> error(status, "UNSUPPORTED_MEDIA_TYPE", "Unsupported request content type.", request);
            default -> error(status, "HTTP_" + status.value(), "Request could not be processed.", request);
        };
    }

    private ResponseEntity<ApiError> respond(HttpStatusCode status, String code, String message, WebRequest request) {
        return ResponseEntity.status(status).contentType(MediaType.APPLICATION_JSON)
                .cacheControl(CacheControl.noStore()).body(error(status, code, message, request));
    }

    private ApiError error(HttpStatusCode status, String code, String message, WebRequest request) {
        String path = request instanceof ServletWebRequest servlet ? servlet.getRequest().getRequestURI() : "";
        return new ApiError(Instant.now(), status.value(), code, message, path);
    }

    private void logUnexpected(Exception exception) {
        // Log the exception type without recording potentially sensitive file, request or database contents.
        LOGGER.error("Unexpected API failure: {}", exception.getClass().getSimpleName());
    }
}
