package exceptions;

import java.io.IOException;
import java.io.Serial;
import java.sql.SQLException;
import java.util.List;

/**
 * Exception chaining: the service catches a checked SQLException and throws its own unchecked
 * exception with the SQLException inside, as the cause. Also shows the mistake that loses the
 * cause, and a multi-catch block.
 *
 * <p>Keywords: exception chaining, wrapping exceptions, cause, getCause, Caused by, root cause,
 * custom exception, checked vs unchecked, SQLException, stack trace, multi-catch.
 *
 * <p>First written: 2026-12-01.
 */
public class ExceptionChaining {

    // Our own exception. It extends RuntimeException, so it is unchecked: callers are not
    // forced to catch it or to add "throws" to every method.
    static class PaymentFailedException extends RuntimeException {
        @Serial
        private static final long serialVersionUID = 1L;    // exceptions are Serializable

        PaymentFailedException(String message, Throwable cause) {
            super(message, cause);                          // keeps the original exception
        }

        PaymentFailedException(String message) {
            super(message);                                 // no cause (for the mistake below)
        }
    }

    // The repository talks to the database. JDBC methods throw the checked SQLException.
    static class PaymentRepository {
        void save(String paymentId) throws SQLException {
            // No real database here: we throw what a JDBC driver would throw.
            throw new SQLException("connection refused for " + paymentId);
        }
    }

    // The service turns the low-level SQLException into an exception about payments, so its
    // callers don't need to know about JDBC. Spring does the same: it wraps SQLException in
    // its own unchecked DataAccessException.
    static class PaymentService {
        private final PaymentRepository repository = new PaymentRepository();

        void pay(String paymentId) {
            try {
                repository.save(paymentId);
            } catch (SQLException e) {
                // RIGHT: pass "e" on as the cause.
                throw new PaymentFailedException("payment " + paymentId + " failed", e);
            }
        }

        void payAndLoseTheCause(String paymentId) {
            try {
                repository.save(paymentId);
            } catch (SQLException e) {
                // WRONG: only the text is kept. The SQLException and its stack trace, which
                // shows where the problem really started, are thrown away.
                throw new PaymentFailedException(e.getMessage());
            }
        }
    }

    public static void main(String[] args) {
        PaymentService service = new PaymentService();

        try {
            service.pay("P1");
        } catch (PaymentFailedException e) {
            System.out.println("message: " + e.getMessage());       // payment P1 failed
            // java.sql.SQLException: connection refused for P1
            System.out.println("getCause(): " + e.getCause());

            // Walk down the chain, like the "Caused by:" lines of e.printStackTrace(). In a
            // real log, read the last "Caused by:" first: it is the root cause.
            for (Throwable t = e; t != null; t = t.getCause()) {
                System.out.println((t == e ? "" : "Caused by: ") + t);
            }
            // exceptions.ExceptionChaining$PaymentFailedException: payment P1 failed
            // Caused by: java.sql.SQLException: connection refused for P1

            // The cause still has its own stack trace, which starts where it was thrown
            StackTraceElement start = e.getCause().getStackTrace()[0];
            System.out.println("started in: " + start.getMethodName());    // save
        }

        try {
            service.payAndLoseTheCause("P2");
        } catch (PaymentFailedException e) {
            System.out.println("getCause(): " + e.getCause());             // null
            // Now the stack trace starts in the service, and save() is gone from it
            StackTraceElement start = e.getStackTrace()[0];
            System.out.println("started in: " + start.getMethodName());    // payAndLoseTheCause
        }

        // Multi-catch (Java 7+): one catch block for exception types that need the same
        // handling. The types can't be parent and child of each other (that won't compile),
        // and "e" can't be given a new value.
        for (String source : List.of("file", "database")) {
            try {
                load(source);
            } catch (IOException | SQLException e) {
                // java.io.IOException: file missing, then java.sql.SQLException: table missing
                System.out.println("multi-catch: " + e);
            }
        }
    }

    private static void load(String source) throws IOException, SQLException {
        if (source.equals("file")) {
            throw new IOException("file missing");
        }
        throw new SQLException("table missing");
    }
}
