package springboot.exception;

import static org.assertj.core.api.Assertions.assertThat;

import java.sql.SQLException;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.ProblemDetail;

/**
 * Unit tests for the error answers that the API tests can't easily cause: an unexpected error
 * (500) and a change the database refuses (409).
 *
 * <p>Keywords: unit test, @RestControllerAdvice, ProblemDetail, 500 Internal Server Error, 409
 * Conflict, DataIntegrityViolationException.
 *
 * <p>First written: 2026-12-01.
 */
// GlobalExceptionHandler is a plain class, so the test can create it with new and call its
// methods directly. No Spring, no server.
class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @Test
    void anUnexpectedErrorGives500AndHidesTheDetails() {
        ProblemDetail problem =
                handler.handleUnexpected(new IllegalStateException("the database password is x"));

        assertThat(problem.getStatus()).isEqualTo(500);
        assertThat(problem.getDetail()).isEqualTo("Something went wrong. Please try again later.");
        assertThat(problem.getDetail()).doesNotContain("password");   // never leak the real error
    }

    @Test
    void aChangeTheDatabaseRefusesGives409() {
        DataIntegrityViolationException ex = new DataIntegrityViolationException(
                "insert failed", new SQLException("Unique index violation: CATEGORIES(NAME)"));

        ProblemDetail problem = handler.handleDataIntegrity(ex);

        assertThat(problem.getStatus()).isEqualTo(409);
        assertThat(problem.getDetail())
                .isEqualTo("This change clashes with data that is already saved.");
    }
}
