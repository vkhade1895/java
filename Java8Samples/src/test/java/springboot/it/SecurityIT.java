package springboot.it;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

/**
 * Integration tests for the security rules in SecurityConfig: what anyone, a USER and an
 * ADMIN may do, and the 401 and 403 answers.
 *
 * <p>Keywords: Spring Security, HTTP Basic, 401 Unauthorized, 403 Forbidden, roles, URL
 * rules, method security, @PreAuthorize, WWW-Authenticate.
 *
 * <p>First written: 2026-12-01.
 */
// The two demo users: admin / admin123 (role ADMIN) and user / user123 (role USER).
class SecurityIT extends IntegrationTestBase {

    private static final String PROBLEM_JSON = "application/problem+json";

    // ---------- Open to anyone ----------

    @Test
    void anyoneCanReadProductsAndCategories() {
        anonymous().get().uri("/api/products").exchange().expectStatus().isOk();
        anonymous().get().uri("/api/categories").exchange().expectStatus().isOk();
    }

    @Test
    void helloAndSwaggerAreOpen() {
        anonymous().get().uri("/hello").exchange().expectStatus().isOk();
        anonymous().get().uri("/v3/api-docs").exchange().expectStatus().isOk();
        anonymous().get().uri("/swagger-ui/index.html").exchange().expectStatus().isOk();
    }

    // ---------- 401: not logged in ----------

    @Test
    void changingDataWithoutLoginReturns401() {
        anonymous().post().uri("/api/products")
                .contentType(MediaType.APPLICATION_JSON)
                .body("{}")
                .exchange()
                .expectStatus().isUnauthorized()
                .expectHeader().valueEquals("WWW-Authenticate", "Basic realm=\"java-samples\"")
                .expectHeader().contentType(PROBLEM_JSON)
                .expectBody().jsonPath("$.status").isEqualTo(401);
    }

    @Test
    void aWrongPasswordReturns401() {
        loggedInAs("admin", "wrong").post().uri("/api/categories")
                .contentType(MediaType.APPLICATION_JSON)
                .body("{\"name\": \"Toys\"}")
                .exchange()
                .expectStatus().isUnauthorized();
    }

    // ---------- What a USER may do ----------

    @Test
    void aUserCanCreateAProduct() {
        long books = createCategory("Books");   // created by admin

        loggedInAs("user", "user123").post().uri("/api/products")
                .contentType(MediaType.APPLICATION_JSON)
                .body("""
                        {"name": "Pen", "price": 1.50, "stock": 1, "categoryId": %d}"""
                        .formatted(books))
                .exchange()
                .expectStatus().isCreated();
    }

    // ---------- 403: logged in, but not allowed ----------

    @Test
    void aUserCannotCreateACategory() {
        // Blocked by a URL rule in SecurityConfig: POST /api/categories needs ADMIN
        loggedInAs("user", "user123").post().uri("/api/categories")
                .contentType(MediaType.APPLICATION_JSON)
                .body("{\"name\": \"Toys\"}")
                .exchange()
                .expectStatus().isForbidden()
                .expectHeader().contentType(PROBLEM_JSON)
                .expectBody().jsonPath("$.detail")
                .isEqualTo("You are logged in, but you are not allowed to do this.");
    }

    @Test
    void aUserCannotDeleteAProduct() {
        long books = createCategory("Books");
        long id = createProduct("Pen", "1.50", books, "[]");

        // Allowed by the URL rules, but blocked by @PreAuthorize on ProductService.delete
        loggedInAs("user", "user123").delete().uri("/api/products/{id}", id)
                .exchange()
                .expectStatus().isForbidden()
                .expectHeader().contentType(PROBLEM_JSON);

        client.get().uri("/api/products/{id}", id).exchange()
                .expectStatus().isOk();   // still there
    }

    // ---------- What an ADMIN may do ----------

    @Test
    void anAdminCanCreateACategoryAndDeleteAProduct() {
        long books = createCategory("Books");   // POST /api/categories as admin
        long id = createProduct("Pen", "1.50", books, "[]");

        loggedInAs("admin", "admin123").delete().uri("/api/products/{id}", id)
                .exchange()
                .expectStatus().isNoContent();
    }
}
