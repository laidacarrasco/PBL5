package eus.mondragon.hemonet.error;

import eus.mondragon.hemonet.common.ConflictException;
import eus.mondragon.hemonet.common.NotFoundException;
import eus.mondragon.hemonet.validation.SchemaValidationException;
import java.time.Instant;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.ServletWebRequest;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

/**
 * Turns every exception into an {@link ApiError}. The parent class already maps the standard Spring MVC
 * exceptions (bad parameters, unknown routes, wrong method...) to a status, and they all end up in
 * {@link #handleExceptionInternal}.
 */
@RestControllerAdvice
public class ApiExceptionHandler extends ResponseEntityExceptionHandler {

    private static final Logger LOG = LoggerFactory.getLogger(ApiExceptionHandler.class);

    @ExceptionHandler
    public ResponseEntity<Object> handleSchemaValidation(SchemaValidationException ex, WebRequest request) {
        return respond(HttpStatus.BAD_REQUEST, ex.getMessage(), ex.getDetails(), new HttpHeaders(), request);
    }

    @ExceptionHandler
    public ResponseEntity<Object> handleNotFound(NotFoundException ex, WebRequest request) {
        return respond(HttpStatus.NOT_FOUND, ex.getMessage(), List.of(), new HttpHeaders(), request);
    }

    @ExceptionHandler
    public ResponseEntity<Object> handleConflict(ConflictException ex, WebRequest request) {
        return respond(HttpStatus.CONFLICT, ex.getMessage(), List.of(), new HttpHeaders(), request);
    }

    /** Anything unexpected: log it, but do not leak internals to the client. */
    @ExceptionHandler
    public ResponseEntity<Object> handleUnexpected(Exception ex, WebRequest request) {
        LOG.error("Unexpected error", ex);
        return respond(HttpStatus.INTERNAL_SERVER_ERROR, "Unexpected error", List.of(), new HttpHeaders(), request);
    }

    /** Bean Validation errors. */
    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(MethodArgumentNotValidException ex,
            HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        List<ErrorDetail> details = ex.getFieldErrors().stream()
                .map(e -> new ErrorDetail(e.getField(), e.getDefaultMessage()))
                .toList();
        return respond(status, "Validation failed", details, headers, request);
    }

    @Override
    protected ResponseEntity<Object> handleHttpMessageNotReadable(HttpMessageNotReadableException ex,
            HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        return respond(status, "Request body is missing or malformed", List.of(), headers, request);
    }

    @Override
    protected ResponseEntity<Object> handleExceptionInternal(Exception ex, Object body, HttpHeaders headers,
            HttpStatusCode status, WebRequest request) {
        // Spring puts the description in the exception itself or, for a few types, in the body argument
        Object problem = ex instanceof ErrorResponse response ? response.getBody() : body;
        String message = problem instanceof ProblemDetail detail ? detail.getDetail() : null;
        return respond(status, message, List.of(), headers, request);
    }

    private static ResponseEntity<Object> respond(HttpStatusCode status, String message, List<ErrorDetail> details,
                                                  HttpHeaders headers, WebRequest request) {
        HttpStatus known = HttpStatus.resolve(status.value());
        String error = known == null ? "Error" : known.getReasonPhrase();
        String path = ((ServletWebRequest) request).getRequest().getRequestURI();
        return ResponseEntity.status(status).headers(headers).body(new ApiError(Instant.now(), status.value(),
                error, message == null ? error : message, path, details));
    }
}
