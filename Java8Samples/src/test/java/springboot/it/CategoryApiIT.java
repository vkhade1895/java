package springboot.it;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

/**
 * Integration tests for every categories endpoint: list with counts, create, duplicates,
 * validation, and the products of one category.
 *
 * <p>Keywords: integration test, REST API test, RestTestClient, 200, 201, 400, 404, 405, 409.
 *
 * <p>First written: 2026-11-30.
 */
class CategoryApiIT extends IntegrationTestBase {

    // ---------- GET /api/categories ----------

    @Test
    void listIsEmptyWhenThereAreNoCategories() {
        client.get().uri("/api/categories").exchange()
                .expectStatus().isOk()
                .expectBody().json("[]");
    }

    @Test
    void listShowsEachCategoryWithItsProductCountSortedByName() {
        long electronics = createCategory("Electronics");
        createCategory("Books");
        createProduct("Laptop", "999.99", electronics, "[]");
        createProduct("Headphones", "59.90", electronics, "[]");

        client.get().uri("/api/categories").exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.length()").isEqualTo(2)
                .jsonPath("$[0].name").isEqualTo("Books")
                .jsonPath("$[0].productCount").isEqualTo(0)       // kept by the LEFT JOIN
                .jsonPath("$[1].name").isEqualTo("Electronics")
                .jsonPath("$[1].productCount").isEqualTo(2);
    }

    // ---------- POST /api/categories ----------

    @Test
    void createReturns201AndTheNewCategory() {
        client.post().uri("/api/categories")
                .contentType(MediaType.APPLICATION_JSON)
                .body("{\"name\": \"  Toys  \"}")
                .exchange()
                .expectStatus().isCreated()
                .expectBody()
                .jsonPath("$.id").exists()
                .jsonPath("$.name").isEqualTo("Toys")              // spaces trimmed
                .jsonPath("$.productCount").isEqualTo(0);
    }

    @Test
    void createReturns409ForANameThatExistsInAnyCase() {
        createCategory("Books");

        client.post().uri("/api/categories")
                .contentType(MediaType.APPLICATION_JSON)
                .body("{\"name\": \"BOOKS\"}")
                .exchange()
                .expectStatus().isEqualTo(409)
                .expectHeader().contentType("application/problem+json")
                .expectBody().jsonPath("$.detail").isEqualTo("Category 'BOOKS' already exists");
    }

    @Test
    void createReturns400ForABlankName() {
        client.post().uri("/api/categories")
                .contentType(MediaType.APPLICATION_JSON)
                .body("{\"name\": \"\"}")
                .exchange()
                .expectStatus().isBadRequest()
                .expectBody().jsonPath("$.errors.name").isEqualTo("must not be blank");
    }

    @Test
    void createReturns400ForANameLongerThan50Characters() {
        client.post().uri("/api/categories")
                .contentType(MediaType.APPLICATION_JSON)
                .body("{\"name\": \"" + "x".repeat(51) + "\"}")
                .exchange()
                .expectStatus().isBadRequest()
                .expectBody().jsonPath("$.errors.name").isEqualTo("size must be between 0 and 50");
    }

    // ---------- GET /api/categories/{id}/products ----------

    @Test
    void productsOfACategoryAreOnlyThatCategorysProducts() {
        long electronics = createCategory("Electronics");
        long books = createCategory("Books");
        createProduct("Laptop", "999.99", electronics, "[\"sale\"]");
        createProduct("Java Basics", "35.00", books, "[]");
        createProduct("Clean Code", "39.50", books, "[]");

        client.get().uri("/api/categories/{id}/products", books).exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.length()").isEqualTo(2)
                .jsonPath("$[0].name").isEqualTo("Clean Code")     // sorted by name
                .jsonPath("$[1].name").isEqualTo("Java Basics")
                .jsonPath("$[0].category").isEqualTo("Books");
    }

    @Test
    void productsOfAnEmptyCategoryIsAnEmptyList() {
        long garden = createCategory("Garden");

        client.get().uri("/api/categories/{id}/products", garden).exchange()
                .expectStatus().isOk()
                .expectBody().json("[]");
    }

    @Test
    void productsOfAMissingCategoryReturns404() {
        client.get().uri("/api/categories/999/products").exchange()
                .expectStatus().isNotFound()
                .expectBody().jsonPath("$.detail").isEqualTo("Category 999 was not found");
    }

    // ---------- Wrong HTTP method ----------

    @Test
    void deleteOnCategoriesReturns405() {
        client.delete().uri("/api/categories").exchange()
                .expectStatus().isEqualTo(405);
    }
}
