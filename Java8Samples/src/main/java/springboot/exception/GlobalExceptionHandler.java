package springboot.exception;

import java.util.Map;
import java.util.TreeMap;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.data.core.PropertyReferenceException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

/**
 * One place that turns exceptions from every controller into clean error answers in the
 * standard ProblemDetail format (RFC 9457), with the right status code.
 *
 * <p>Keywords: @RestControllerAdvice, @ExceptionHandler, ProblemDetail, RFC 9457,
 * ResponseEntityExceptionHandler, MethodArgumentNotValidException, 400, 403, 404, 409, 500.
 *
 * <p>First written: 2026-11-26.
 */
// @RestControllerAdvice = @ControllerAdvice + @ResponseBody: its @ExceptionHandler methods
// handle exceptions thrown by any controller, and what they return becomes the response body.
//
// Extending ResponseEntityExceptionHandler gives ProblemDetail answers for Spring's own errors
// too: bad JSON (400), a wrong type in the URL like /api/products/abc (400), a wrong HTTP
// method (405) and a wrong content type (415).
//
// An error answer looks like this (Content-Type: application/problem+json):
//   {"detail": "Product 99 was not found", "status": 404, "title": "Not Found"}
@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

    // SLF4J is the logging API Spring Boot uses (Logback writes the logs)
    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    // 404 Not Found. A ProblemDetail return value sets the status code too.
    @ExceptionHandler(ResourceNotFoundException.class)
    public ProblemDetail handleNotFound(ResourceNotFoundException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, ex.getMessage());
    }

    // 409 Conflict: the request is fine, but it clashes with what is already saved
    @ExceptionHandler(DuplicateResourceException.class)
    public ProblemDetail handleDuplicate(DuplicateResourceException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, ex.getMessage());
    }

    // 409 Conflict from @Version: another transaction saved the same product first.
    // (Hibernate throws its own exception; Spring turns it into this one.)
    @ExceptionHandler(OptimisticLockingFailureException.class)
    public ProblemDetail handleOptimisticLock(OptimisticLockingFailureException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT,
                "Someone else changed this item at the same time. Load it again and retry.");
    }

    // 400 Bad Request for a sort field that doesn't exist, like /api/products/paged?sort=nope
    @ExceptionHandler(PropertyReferenceException.class)
    public ProblemDetail handleUnknownSortField(PropertyReferenceException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST,
                "Unknown sort field: " + ex.getPropertyName());
    }

    // 409 Conflict when the database itself refuses a change, for example a UNIQUE column.
    // Two requests that create the same category at the same moment can both pass the check
    // in CategoryService; the database then stops the second one, and this answers 409, not 500.
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ProblemDetail handleDataIntegrity(DataIntegrityViolationException ex) {
        log.warn("The database refused a change: {}", ex.getMostSpecificCause().getMessage());
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT,
                "This change clashes with data that is already saved.");
    }

    // 403 Forbidden from @PreAuthorize (method security). Without this, the catch-all below
    // would turn it into a 500. (A URL rule in SecurityConfig answers 403 by itself.)
    @ExceptionHandler(AccessDeniedException.class)
    public ProblemDetail handleAccessDenied(AccessDeniedException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.FORBIDDEN,
                "You are logged in, but you are not allowed to do this.");
    }

    // 500 for anything else. Log the full error for us, but never send the stack trace to
    // the client: it shows how the app is built.
    @ExceptionHandler(Exception.class)
    public ProblemDetail handleUnexpected(Exception ex) {
        log.error("Unexpected error", ex);
        return ProblemDetail.forStatusAndDetail(HttpStatus.INTERNAL_SERVER_ERROR,
                "Something went wrong. Please try again later.");
    }

    // 400 Bad Request when @Valid finds broken rules. Spring already builds the ProblemDetail;
    // we add an "errors" field with one message per field, for example:
    //   "errors": {"name": "must not be blank", "price": "must be greater than 0"}
    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(
            MethodArgumentNotValidException ex, HttpHeaders headers, HttpStatusCode status,
            WebRequest request) {
        Map<String, String> errors = new TreeMap<>();   // sorted by field name
        ex.getBindingResult().getFieldErrors()
                .forEach(error -> errors.put(error.getField(), error.getDefaultMessage()));
        ProblemDetail problem = ex.getBody();
        problem.setDetail("Some fields are not valid.");
        problem.setProperty("errors", errors);
        return handleExceptionInternal(ex, problem, headers, status, request);
    }
}
