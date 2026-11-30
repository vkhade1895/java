package springboot.exception;

import java.io.Serial;

/**
 * Thrown when a new item would break a unique rule, like a second category called "Books".
 * GlobalExceptionHandler turns it into a "409 Conflict" answer.
 *
 * <p>Keywords: custom exception, unchecked exception, 409 Conflict, unique constraint.
 *
 * <p>First written: 2026-11-26.
 */
public class DuplicateResourceException extends RuntimeException {

    @Serial
    private static final long serialVersionUID = 1L;

    public DuplicateResourceException(String message) {
        super(message);
    }
}
