package springboot.it;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

/**
 * Integration tests that show where RequestIdFilter and ControllerLoggingInterceptor run: the
 * filter on every request, the interceptor only for /api requests that get past the security
 * filters.
 *
 * <p>Keywords: servlet filter, HandlerInterceptor, X-Request-Id, request flow, filter vs
 * interceptor, Spring Security filter chain.
 *
 * <p>First written: 2026-12-01.
 */
class FilterAndInterceptorIT extends IntegrationTestBase {

    private static final String REQUEST_ID = "X-Request-Id";
    private static final String HANDLED_BY = "X-Handled-By";

    // ---------- The filter: every request ----------

    @Test
    void everyAnswerGetsANewRequestId() {
        client.get().uri("/hello").exchange()
                .expectStatus().isOk()
                .expectHeader().value(REQUEST_ID, id ->
                        assertThat(id).matches("[0-9a-f-]{36}"));   // a random UUID
    }

    @Test
    void aRequestIdSentByTheClientIsKept() {
        client.get().uri("/api/products").header(REQUEST_ID, "order-123").exchange()
                .expectHeader().valueEquals(REQUEST_ID, "order-123");
    }

    @Test
    void anUnsafeRequestIdIsReplaced() {
        client.get().uri("/api/products").header(REQUEST_ID, "<script>").exchange()
                .expectHeader().value(REQUEST_ID, id -> assertThat(id).isNotEqualTo("<script>"));
    }

    // ---------- The interceptor: only /api, and only past the security filters ----------

    @Test
    void theInterceptorNamesTheControllerMethod() {
        client.get().uri("/api/products").exchange()
                .expectStatus().isOk()
                .expectHeader().valueEquals(HANDLED_BY, "ProductController.getAll");
    }

    @Test
    void theInterceptorSkipsUrlsOutsideApi() {
        client.get().uri("/hello").exchange()
                .expectHeader().exists(REQUEST_ID)          // the filter ran
                .expectHeader().doesNotExist(HANDLED_BY);   // the interceptor didn't
    }

    @Test
    void aRequestRejectedByTheSecurityFiltersNeverReachesTheInterceptor() {
        // RequestIdFilter runs first, then a Spring Security filter says 401, so the request
        // never reaches DispatcherServlet, the interceptor or the controller
        anonymous().post().uri("/api/categories")
                .contentType(MediaType.APPLICATION_JSON)
                .body("{\"name\": \"Toys\"}")
                .exchange()
                .expectStatus().isUnauthorized()
                .expectHeader().exists(REQUEST_ID)
                .expectHeader().doesNotExist(HANDLED_BY);
    }

    @Test
    void aPreAuthorizeRejectionComesAfterTheInterceptor() {
        // The URL rules let any logged-in user send DELETE, so the interceptor and the
        // controller run. Then @PreAuthorize on ProductService.delete says 403.
        long id = createProduct("Pen", "1.50", createCategory("Books"), "[]");

        loggedInAs("user", "user123").delete().uri("/api/products/{id}", id).exchange()
                .expectStatus().isForbidden()
                .expectHeader().valueEquals(HANDLED_BY, "ProductController.delete");
    }
}
