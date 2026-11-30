package springboot.it;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

/**
 * Integration tests for every products endpoint: each success and each error answer, against
 * the real running app and database.
 *
 * <p>Keywords: integration test, REST API test, RestTestClient, status codes, jsonPath,
 * ProblemDetail, 200, 201, 204, 400, 404, 405, 415.
 *
 * <p>First written: 2026-11-30.
 */
// Each test: Arrange (create data), Act (send a request), Assert (check the status and JSON).
class ProductApiIT extends IntegrationTestBase {

    private static final String PROBLEM_JSON = "application/problem+json";

    // ---------- GET /api/products ----------

    @Test
    void listIsEmptyWhenThereAreNoProducts() {
        client.get().uri("/api/products").exchange()
                .expectStatus().isOk()
                .expectBody().json("[]");
    }

    @Test
    void listReturnsAllProductsSortedByName() {
        long electronics = createCategory("Electronics");
        createProduct("Laptop", "999.99", electronics, "[\"sale\"]");
        createProduct("Headphones", "59.90", electronics, "[]");

        client.get().uri("/api/products").exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.length()").isEqualTo(2)
                .jsonPath("$[0].name").isEqualTo("Headphones")
                .jsonPath("$[1].name").isEqualTo("Laptop");
    }

    @Test
    void searchByNameIgnoresCase() {
        long electronics = createCategory("Electronics");
        createProduct("Laptop", "999.99", electronics, "[]");
        createProduct("Headphones", "59.90", electronics, "[]");

        client.get().uri("/api/products?name=LAP").exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.length()").isEqualTo(1)
                .jsonPath("$[0].name").isEqualTo("Laptop");
    }

    @Test
    void searchWithNoMatchReturnsAnEmptyList() {
        long electronics = createCategory("Electronics");
        createProduct("Laptop", "999.99", electronics, "[]");

        client.get().uri("/api/products?name=phone").exchange()
                .expectStatus().isOk()
                .expectBody().json("[]");
    }

    // ---------- GET /api/products/paged ----------

    @Test
    void pagedListReturnsOnePageSortedAsAsked() {
        long electronics = createCategory("Electronics");
        // Saved in a different order from the answer, so the test fails if the sort is ignored
        createProduct("Mouse", "19.99", electronics, "[]");
        createProduct("Laptop", "999.99", electronics, "[]");
        createProduct("Headphones", "59.90", electronics, "[]");

        client.get().uri("/api/products/paged?page=0&size=2&sort=price,desc").exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.content.length()").isEqualTo(2)
                .jsonPath("$.content[0].name").isEqualTo("Laptop")       // most expensive first
                .jsonPath("$.content[1].name").isEqualTo("Headphones")
                .jsonPath("$.page.number").isEqualTo(0)
                .jsonPath("$.page.size").isEqualTo(2)
                .jsonPath("$.page.totalElements").isEqualTo(3)
                .jsonPath("$.page.totalPages").isEqualTo(2);
    }

    @Test
    void theLastPageHasTheRest() {
        long electronics = createCategory("Electronics");
        createProduct("Laptop", "999.99", electronics, "[\"sale\"]");
        createProduct("Headphones", "59.90", electronics, "[]");
        createProduct("Mouse", "19.99", electronics, "[]");

        client.get().uri("/api/products/paged?page=1&size=2&sort=name").exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.content.length()").isEqualTo(1)
                .jsonPath("$.content[0].name").isEqualTo("Mouse")
                .jsonPath("$.content[0].category").isEqualTo("Electronics");
    }

    @Test
    void anUnknownSortFieldReturns400() {
        client.get().uri("/api/products/paged?sort=nope").exchange()
                .expectStatus().isBadRequest()
                .expectBody().jsonPath("$.detail").isEqualTo("Unknown sort field: nope");
    }

    // ---------- GET /api/products/{id} ----------

    @Test
    void getByIdReturnsTheProductWithAllItsRelationships() {
        long books = createCategory("Books");
        long id = createProduct("Java Basics", "35.00", books, "[\"new\", \"sale\"]");

        client.get().uri("/api/products/{id}", id).exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.id").isEqualTo(id)
                .jsonPath("$.name").isEqualTo("Java Basics")
                .jsonPath("$.price").isEqualTo(35.0)
                .jsonPath("$.status").isEqualTo("ACTIVE")         // the default
                .jsonPath("$.category").isEqualTo("Books")        // many-to-one
                .jsonPath("$.description").isEqualTo("About Java Basics")   // one-to-one
                .jsonPath("$.tags[0]").isEqualTo("new")           // many-to-many
                .jsonPath("$.tags[1]").isEqualTo("sale")
                .jsonPath("$.version").isEqualTo(0)
                .jsonPath("$.createdAt").exists();
    }

    @Test
    void getByIdReturns404ForAMissingProduct() {
        client.get().uri("/api/products/999").exchange()
                .expectStatus().isNotFound()
                .expectHeader().contentType(PROBLEM_JSON)
                .expectBody()
                .jsonPath("$.status").isEqualTo(404)
                .jsonPath("$.detail").isEqualTo("Product 999 was not found");
    }

    @Test
    void getByIdReturns400WhenTheIdIsNotANumber() {
        client.get().uri("/api/products/abc").exchange()
                .expectStatus().isBadRequest();
    }

    // ---------- POST /api/products ----------

    @Test
    void createReturns201WithLocationAndCleanTags() {
        long electronics = createCategory("Electronics");

        client.post().uri("/api/products")
                .contentType(MediaType.APPLICATION_JSON)
                .body("""
                        {"name": "Laptop", "price": 999.99, "stock": 5, "categoryId": %d,
                         "tags": [" Sale ", "NEW"]}""".formatted(electronics))
                .exchange()
                .expectStatus().isCreated()
                .expectHeader().value("Location",
                        location -> assertThat(location).matches(".*/api/products/\\d+"))
                .expectBody()
                .jsonPath("$.name").isEqualTo("Laptop")
                .jsonPath("$.category").isEqualTo("Electronics")
                .jsonPath("$.tags[0]").isEqualTo("new")           // trimmed, lower case, sorted
                .jsonPath("$.tags[1]").isEqualTo("sale");
    }

    @Test
    void createSavesTheStatusWhenItIsGiven() {
        long books = createCategory("Books");

        client.post().uri("/api/products")
                .contentType(MediaType.APPLICATION_JSON)
                .body("""
                        {"name": "Old Atlas", "price": 15.50, "stock": 0, "categoryId": %d,
                         "status": "DISCONTINUED"}""".formatted(books))
                .exchange()
                .expectStatus().isCreated()
                .expectBody().jsonPath("$.status").isEqualTo("DISCONTINUED");
    }

    @Test
    void createReusesATagThatAlreadyExists() {
        long electronics = createCategory("Electronics");
        createProduct("Laptop", "999.99", electronics, "[\"sale\"]");
        createProduct("Mouse", "19.99", electronics, "[\"sale\"]");

        client.get().uri("/api/products").exchange()
                .expectBody()
                .jsonPath("$[0].tags[0]").isEqualTo("sale")
                .jsonPath("$[1].tags[0]").isEqualTo("sale");
    }

    @Test
    void createReturns400WithOneMessagePerBrokenField() {
        client.post().uri("/api/products")
                .contentType(MediaType.APPLICATION_JSON)
                .body("""
                        {"name": " ", "price": -5, "tags": [""]}""")
                .exchange()
                .expectStatus().isBadRequest()
                .expectHeader().contentType(PROBLEM_JSON)
                .expectBody()
                .jsonPath("$.detail").isEqualTo("Some fields are not valid.")
                .jsonPath("$.errors.name").isEqualTo("must not be blank")
                .jsonPath("$.errors.price").isEqualTo("must be greater than 0")
                .jsonPath("$.errors.stock").isEqualTo("must not be null")
                .jsonPath("$.errors.categoryId").isEqualTo("must not be null")
                .jsonPath("$.errors['tags[]']").isEqualTo("must not be blank");
    }

    @Test
    void createReturns400WhenThePriceHasMoreThanTwoDecimals() {
        long books = createCategory("Books");

        client.post().uri("/api/products")
                .contentType(MediaType.APPLICATION_JSON)
                .body("""
                        {"name": "Pen", "price": 1.999, "stock": 1, "categoryId": %d}"""
                        .formatted(books))
                .exchange()
                .expectStatus().isBadRequest()
                .expectBody().jsonPath("$.errors.price").exists();
    }

    @Test
    void createReturns400ForAnUnknownStatus() {
        long books = createCategory("Books");

        client.post().uri("/api/products")
                .contentType(MediaType.APPLICATION_JSON)
                .body("""
                        {"name": "Pen", "price": 1.50, "stock": 1, "categoryId": %d,
                         "status": "SOLD_OUT"}""".formatted(books))
                .exchange()
                .expectStatus().isBadRequest();
    }

    @Test
    void createReturns400ForBrokenJson() {
        client.post().uri("/api/products")
                .contentType(MediaType.APPLICATION_JSON)
                .body("{\"name\": ")
                .exchange()
                .expectStatus().isBadRequest()
                .expectBody().jsonPath("$.detail").isEqualTo("Failed to read request");
    }

    @Test
    void createReturns415WhenTheBodyIsNotJson() {
        client.post().uri("/api/products")
                .contentType(MediaType.TEXT_PLAIN)
                .body("Laptop")
                .exchange()
                .expectStatus().isEqualTo(415);
    }

    @Test
    void createReturns404ForAnUnknownCategory() {
        client.post().uri("/api/products")
                .contentType(MediaType.APPLICATION_JSON)
                .body("""
                        {"name": "Pen", "price": 1.50, "stock": 1, "categoryId": 999}""")
                .exchange()
                .expectStatus().isNotFound()
                .expectBody().jsonPath("$.detail").isEqualTo("Category 999 was not found");
    }

    // ---------- PUT /api/products/{id} ----------

    @Test
    void updateReplacesTheProductAndMovesItToAnotherCategory() {
        long electronics = createCategory("Electronics");
        long garden = createCategory("Garden");
        long id = createProduct("Lamp", "24.99", electronics, "[\"new\"]");

        client.put().uri("/api/products/{id}", id)
                .contentType(MediaType.APPLICATION_JSON)
                .body("""
                        {"name": "Garden Lamp", "price": 29.99, "stock": 3, "categoryId": %d,
                         "description": "Solar", "manufacturer": "Sunny", "tags": ["outdoor"]}"""
                        .formatted(garden))
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.name").isEqualTo("Garden Lamp")
                .jsonPath("$.category").isEqualTo("Garden")
                .jsonPath("$.description").isEqualTo("Solar")
                .jsonPath("$.tags.length()").isEqualTo(1)
                .jsonPath("$.tags[0]").isEqualTo("outdoor")
                .jsonPath("$.version").isEqualTo(1);              // @Version went up

        // The category counts follow the move
        client.get().uri("/api/categories").exchange()
                .expectBody()
                .jsonPath("$[?(@.name == 'Electronics')].productCount").isEqualTo(0)
                .jsonPath("$[?(@.name == 'Garden')].productCount").isEqualTo(1);
    }

    @Test
    void updateReturns404ForAMissingProduct() {
        long books = createCategory("Books");

        client.put().uri("/api/products/999")
                .contentType(MediaType.APPLICATION_JSON)
                .body("""
                        {"name": "Pen", "price": 1.50, "stock": 1, "categoryId": %d}"""
                        .formatted(books))
                .exchange()
                .expectStatus().isNotFound()
                .expectBody().jsonPath("$.detail").isEqualTo("Product 999 was not found");
    }

    @Test
    void updateReturns404ForAnUnknownCategory() {
        long books = createCategory("Books");
        long id = createProduct("Pen", "1.50", books, "[]");

        client.put().uri("/api/products/{id}", id)
                .contentType(MediaType.APPLICATION_JSON)
                .body("""
                        {"name": "Pen", "price": 1.50, "stock": 1, "categoryId": 999}""")
                .exchange()
                .expectStatus().isNotFound()
                .expectBody().jsonPath("$.detail").isEqualTo("Category 999 was not found");
    }

    @Test
    void updateReturns400ForAnInvalidBody() {
        long books = createCategory("Books");
        long id = createProduct("Pen", "1.50", books, "[]");

        client.put().uri("/api/products/{id}", id)
                .contentType(MediaType.APPLICATION_JSON)
                .body("{\"name\": \"\"}")
                .exchange()
                .expectStatus().isBadRequest()
                .expectBody().jsonPath("$.errors.name").isEqualTo("must not be blank");
    }

    // ---------- PATCH /api/products/{id}/price ----------

    @Test
    void patchChangesOnlyThePrice() {
        long electronics = createCategory("Electronics");
        long id = createProduct("Laptop", "999.99", electronics, "[\"sale\"]");

        client.patch().uri("/api/products/{id}/price", id)
                .contentType(MediaType.APPLICATION_JSON)
                .body("{\"price\": 899.00}")
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.price").isEqualTo(899.0)
                .jsonPath("$.name").isEqualTo("Laptop")           // the rest stays the same
                .jsonPath("$.tags[0]").isEqualTo("sale")
                .jsonPath("$.version").isEqualTo(1);
    }

    @Test
    void patchReturns400ForAZeroPrice() {
        long electronics = createCategory("Electronics");
        long id = createProduct("Laptop", "999.99", electronics, "[]");

        client.patch().uri("/api/products/{id}/price", id)
                .contentType(MediaType.APPLICATION_JSON)
                .body("{\"price\": 0}")
                .exchange()
                .expectStatus().isBadRequest()
                .expectBody().jsonPath("$.errors.price").isEqualTo("must be greater than 0");
    }

    @Test
    void patchReturns404ForAMissingProduct() {
        client.patch().uri("/api/products/999/price")
                .contentType(MediaType.APPLICATION_JSON)
                .body("{\"price\": 10}")
                .exchange()
                .expectStatus().isNotFound();
    }

    // ---------- DELETE /api/products/{id} ----------

    @Test
    void deleteReturns204AndTheProductIsGone() {
        long electronics = createCategory("Electronics");
        long id = createProduct("Laptop", "999.99", electronics, "[\"sale\"]");
        // Read it once, so it is in the cache. Then the 404 below also proves that DELETE
        // removed it from the cache (@CacheEvict).
        client.get().uri("/api/products/{id}", id).exchange()
                .expectStatus().isOk();

        client.delete().uri("/api/products/{id}", id).exchange()
                .expectStatus().isNoContent()
                .expectBody().isEmpty();

        client.get().uri("/api/products/{id}", id).exchange()
                .expectStatus().isNotFound();
        // The category stays (no cascade from product to category)
        client.get().uri("/api/categories").exchange()
                .expectBody().jsonPath("$[0].name").isEqualTo("Electronics");
    }

    @Test
    void deleteReturns404ForAMissingProduct() {
        client.delete().uri("/api/products/999").exchange()
                .expectStatus().isNotFound();
    }

    // ---------- Wrong HTTP method ----------

    @Test
    void deleteOnTheListUrlReturns405() {
        client.delete().uri("/api/products").exchange()
                .expectStatus().isEqualTo(405)
                .expectHeader().contentType(PROBLEM_JSON);
    }
}
