package springboot.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import springboot.web.ControllerLoggingInterceptor;

/**
 * Spring MVC settings: here, which URLs ControllerLoggingInterceptor runs for.
 *
 * <p>Keywords: WebMvcConfigurer, addInterceptors, InterceptorRegistry, path patterns.
 *
 * <p>First written: 2026-12-01.
 */
// A filter is registered just by being a @Component (see RequestIdFilter). An interceptor must
// be added here, in a WebMvcConfigurer, where you also choose its URLs.
@Configuration
public class WebConfig implements WebMvcConfigurer {

    private final ControllerLoggingInterceptor controllerLoggingInterceptor;

    public WebConfig(ControllerLoggingInterceptor controllerLoggingInterceptor) {
        this.controllerLoggingInterceptor = controllerLoggingInterceptor;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        // Only the API: /hello and Swagger are not intercepted
        registry.addInterceptor(controllerLoggingInterceptor).addPathPatterns("/api/**");
    }
}
