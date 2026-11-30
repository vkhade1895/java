package springboot.it;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

/**
 * Integration tests for GET /hello and the Swagger (OpenAPI) spec. It also saves the spec to
 * openapi.yaml, so the file in the project is always up to date.
 *
 * <p>Keywords: integration test, OpenAPI, Swagger UI, springdoc, /v3/api-docs, profiles.
 *
 * <p>First written: 2026-11-30.
 */
class HelloAndApiDocsIT extends IntegrationTestBase {

    // The spec file, in the Java8Samples folder (the folder Maven runs the tests in)
    private static final Path SPEC_FILE = Path.of("openapi.yaml");

    @Test
    void helloReturnsTheWelcomeMessage() {
        // The test profile doesn't use application-dev.yml, so this is the message from
        // application.yml
        client.get().uri("/hello").exchange()
                .expectStatus().isOk()
                .expectBody(String.class)
                .isEqualTo("Hello from Spring Boot! "
                        + "(app: java-samples, help: support@example.com)");
    }

    @Test
    void specListsEveryEndpoint() {
        client.get().uri("/v3/api-docs").exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.info.title").isEqualTo("Java Samples API")
                .jsonPath("$.paths['/hello'].get").exists()
                .jsonPath("$.paths['/api/products'].get").exists()
                .jsonPath("$.paths['/api/products'].post").exists()
                .jsonPath("$.paths['/api/products/paged'].get").exists()
                .jsonPath("$.paths['/api/products/{id}'].get").exists()
                .jsonPath("$.paths['/api/products/{id}'].put").exists()
                .jsonPath("$.paths['/api/products/{id}'].delete").exists()
                .jsonPath("$.paths['/api/products/{id}/price'].patch").exists()
                .jsonPath("$.paths['/api/categories'].get").exists()
                .jsonPath("$.paths['/api/categories'].post").exists()
                .jsonPath("$.paths['/api/categories/{id}/products'].get").exists();
    }

    @Test
    void swaggerUiPageIsAvailable() {
        client.get().uri("/swagger-ui/index.html").exchange()
                .expectStatus().isOk();
    }

    @Test
    void saveTheSpecAsYaml() throws IOException {
        String yaml = client.get().uri("/v3/api-docs.yaml").exchange()
                .expectStatus().isOk()
                .expectBody(String.class)
                .returnResult().getResponseBody();

        assertThat(yaml).contains("openapi:", "/api/products");
        Files.writeString(SPEC_FILE, yaml);
    }
}
