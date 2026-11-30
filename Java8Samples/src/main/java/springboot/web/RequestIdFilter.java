package springboot.web;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * A servlet filter that gives every request an id, puts it in every log line, sends it back
 * in the X-Request-Id header, and logs how long the whole request took.
 *
 * <p>Keywords: servlet filter, OncePerRequestFilter, @Order, FilterChain, MDC, request id,
 * correlation id, logging, filter vs interceptor.
 *
 * <p>First written: 2026-12-01.
 */
// A FILTER works at the servlet level, before Spring MVC:
//   request -> RequestIdFilter -> Spring Security filters -> DispatcherServlet -> controller
// It sees EVERY request: also the ones Spring Security rejects (401, 403), Swagger, and URLs
// with no controller. Use filters for things every request needs: request ids, logging,
// security, CORS. (Compare with ControllerLoggingInterceptor.)
//
// OncePerRequestFilter: Spring's base class that makes sure the filter runs only once per
// request, even when the request is forwarded inside the server.
// @Component: Spring Boot registers it for all URLs.
// @Order(HIGHEST_PRECEDENCE): run it first, before Spring Security, so even a 401 answer
// has a request id.
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class RequestIdFilter extends OncePerRequestFilter {

    public static final String HEADER = "X-Request-Id";
    public static final String MDC_KEY = "requestId";

    private static final Logger log = LoggerFactory.getLogger(RequestIdFilter.class);

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {
        String requestId = requestIdFrom(request);
        long start = System.nanoTime();

        // MDC (Mapped Diagnostic Context): values added to every log line of this thread.
        // application.yml prints it with logging.pattern.level.
        MDC.put(MDC_KEY, requestId);
        response.setHeader(HEADER, requestId);
        try {
            chain.doFilter(request, response);   // pass the request on to the next filter
        } finally {
            long millis = (System.nanoTime() - start) / 1_000_000;
            log.info("{} {} -> {} in {} ms", request.getMethod(), request.getRequestURI(),
                    response.getStatus(), millis);
            // The MDC lives in a ThreadLocal and Tomcat reuses threads, so always clean up
            MDC.remove(MDC_KEY);
        }
    }

    // Keep the client's id, so one id follows a request through many services. Accept only
    // short ids with safe characters, because the id goes into the logs (no log injection).
    private static String requestIdFrom(HttpServletRequest request) {
        String fromClient = request.getHeader(HEADER);
        if (fromClient != null && fromClient.matches("[A-Za-z0-9-]{1,64}")) {
            return fromClient;
        }
        return UUID.randomUUID().toString();
    }
}
