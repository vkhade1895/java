package springboot.it;

import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.client.RestTestClient;
import springboot.dto.CategoryResponse;
import springboot.dto.ProductResponse;
import springboot.repository.CategoryRepository;
import springboot.repository.ProductRepository;
import springboot.repository.TagRepository;

/**
 * The shared setup of the integration tests: start the real app on a free port, send real HTTP
 * requests to it, and start every test with an empty database.
 *
 * <p>Keywords: integration test, @SpringBootTest(webEnvironment = RANDOM_PORT), @LocalServerPort,
 * RestTestClient, @ActiveProfiles, @BeforeEach, test data setup, HTTP Basic login.
 *
 * <p>First written: 2026-11-30.
 */
// Unit test vs integration test: a unit test checks one class with mocks. An integration test
// checks that the parts work together for real: HTTP -> controller -> service -> repository
// -> database, and back as JSON.
//
// RANDOM_PORT: start the real Tomcat server on a free port, so tests never clash with an app
// that is already running on 8080. The "test" profile (src/test/resources/application-test.yml)
// uses an in-memory database.
// The class is abstract: it has no tests of its own. ProductApiIT and the others extend it.
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
abstract class IntegrationTestBase {

    @LocalServerPort   // the free port that the server got
    private int port;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private TagRepository tagRepository;

    @Autowired
    private CategoryRepository categoryRepository;

    // RestTestClient (Spring Framework 7) sends real HTTP requests and checks the answers.
    // "client" logs in as admin, who may do everything, so the API tests are about the API.
    // SecurityIT uses anonymous() and loggedInAs(...) to test the security rules.
    protected RestTestClient client;

    @BeforeEach
    void startWithAnEmptyDatabase() {
        client = loggedInAs("admin", "admin123");
        // Products first: they point to tags and categories (foreign keys)
        productRepository.deleteAll();
        tagRepository.deleteAll();
        categoryRepository.deleteAll();
    }

    // A client that sends no login
    protected RestTestClient anonymous() {
        return RestTestClient.bindToServer().baseUrl("http://localhost:" + port).build();
    }

    // A client that sends "Authorization: Basic ..." with this user name and password
    protected RestTestClient loggedInAs(String username, String password) {
        return RestTestClient.bindToServer()
                .baseUrl("http://localhost:" + port)
                .defaultHeaders(headers -> headers.setBasicAuth(username, password))
                .build();
    }

    // Helpers that create test data through the API itself, and return the new id

    protected long createCategory(String name) {
        CategoryResponse created = client.post().uri("/api/categories")
                .contentType(MediaType.APPLICATION_JSON)
                .body("{\"name\": \"" + name + "\"}")
                .exchange()
                .expectStatus().isCreated()
                .expectBody(CategoryResponse.class)
                .returnResult().getResponseBody();
        return created.id();
    }

    protected long createProduct(String name, String price, long categoryId, String tagsJson) {
        ProductResponse created = client.post().uri("/api/products")
                .contentType(MediaType.APPLICATION_JSON)
                .body("""
                        {"name": "%s", "price": %s, "stock": 5, "categoryId": %d,
                         "description": "About %s", "manufacturer": "Acme", "tags": %s}
                        """.formatted(name, price, categoryId, name, tagsJson))
                .exchange()
                .expectStatus().isCreated()
                .expectBody(ProductResponse.class)
                .returnResult().getResponseBody();
        return created.id();
    }
}
