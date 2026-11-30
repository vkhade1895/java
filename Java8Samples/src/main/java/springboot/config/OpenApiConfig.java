package springboot.config;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.servers.Server;
import org.springframework.context.annotation.Configuration;

/**
 * The title and description of the API in the Swagger (OpenAPI) spec. springdoc builds the
 * rest of the spec by reading the controllers.
 *
 * <p>Keywords: OpenAPI, Swagger, springdoc, @OpenAPIDefinition, @Info, API documentation.
 *
 * <p>First written: 2026-11-30.
 */
// With the app running:
//   http://localhost:8080/swagger-ui.html   the Swagger UI: read and try every endpoint
//   http://localhost:8080/v3/api-docs       the spec as JSON (add .yaml for YAML)
// OpenAPI is the name of the standard; Swagger is the older name and the tools around it.
@Configuration
@OpenAPIDefinition(
        info = @Info(
                title = "Java Samples API",
                version = "1.0",
                description = "A small products and categories API, built to study Spring Boot."),
        // Without this, the spec shows the address of whatever server made it (in the tests,
        // a random port)
        servers = @Server(url = "http://localhost:8080", description = "The app on your computer"))
public class OpenApiConfig {
}
