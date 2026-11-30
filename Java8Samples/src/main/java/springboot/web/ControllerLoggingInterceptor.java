package springboot.web;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * A Spring MVC interceptor that knows which controller method handles the request. It names
 * the method in the X-Handled-By header and logs how long the controller took.
 *
 * <p>Keywords: HandlerInterceptor, preHandle, postHandle, afterCompletion, HandlerMethod,
 * WebMvcConfigurer, filter vs interceptor.
 *
 * <p>First written: 2026-12-01.
 */
// An INTERCEPTOR works inside Spring MVC, after DispatcherServlet has picked the handler
// (usually a controller method):
//   request -> filters -> DispatcherServlet -> preHandle -> controller -> postHandle
//           -> afterCompletion
// In a REST controller, the JSON is written inside the controller step, before postHandle.
// WebConfig limits it to /api/**. It knows the controller method, so use it for checks or
// logs that depend on the controller. (An unknown /api URL has no controller method, so it
// gets no X-Handled-By header.)
// A request that a URL rule in SecurityConfig rejects never gets here. A 403 from
// @PreAuthorize comes later, from the service, so preHandle has already run.
@Component
public class ControllerLoggingInterceptor implements HandlerInterceptor {

    public static final String HEADER = "X-Handled-By";

    private static final Logger log = LoggerFactory.getLogger(ControllerLoggingInterceptor.class);
    private static final String START = "startNanos";

    // Before the controller. Return false to stop the request here (the controller won't run).
    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response,
                             Object handler) {
        if (handler instanceof HandlerMethod method) {
            // For study only: a real app would just log this, not show class names to clients
            response.setHeader(HEADER, method.getBeanType().getSimpleName() + "."
                    + method.getMethod().getName());
        }
        request.setAttribute(START, System.nanoTime());
        return true;
    }

    // postHandle (not used here) runs after the controller but before the view is rendered.
    // In a REST API the JSON is already written by then, so it can't change the answer.

    // After everything, even when the controller threw an exception (ex is then not null)
    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response,
                                Object handler, Exception ex) {
        long millis = (System.nanoTime() - (long) request.getAttribute(START)) / 1_000_000;
        log.info("Controller {} answered {} in {} ms", response.getHeader(HEADER),
                response.getStatus(), millis);
    }
}
