package springboot.exception;

import java.io.Serial;

/**
 * Thrown when a product or category with the given id doesn't exist. GlobalExceptionHandler
 * turns it into a "404 Not Found" answer.
 *
 * <p>Keywords: custom exception, unchecked exception, RuntimeException, 404 Not Found.
 *
 * <p>First written: 2026-11-26.
 */
// Unchecked (extends RuntimeException): callers don't have to catch it, and by default
// @Transactional rolls back for unchecked exceptions.
public class ResourceNotFoundException extends RuntimeException {

    @Serial
    private static final long serialVersionUID = 1L;

    public ResourceNotFoundException(String resource, Long id) {
        super(resource + " " + id + " was not found");
    }
}
