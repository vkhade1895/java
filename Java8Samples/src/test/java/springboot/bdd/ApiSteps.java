package springboot.bdd;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.fail;

import com.jayway.jsonpath.JsonPath;
import io.cucumber.datatable.DataTable;
import io.cucumber.java.Before;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import java.math.BigDecimal;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.client.EntityExchangeResult;
import org.springframework.test.web.servlet.client.RestTestClient;
import springboot.repository.CategoryRepository;
import springboot.repository.ProductRepository;
import springboot.repository.TagRepository;

/**
 * The step definitions: the Java code behind each Given / When / Then line of the .feature
 * files. The steps are general (send a request, check a field), so new scenarios need no new
 * Java code.
 *
 * <p>Keywords: Cucumber, step definitions, @Given, @When, @Then, @Before hook, DataTable,
 * DocString, Cucumber expressions, JsonPath, RestTestClient, HTTP Basic login.
 *
 * <p>First written: 2026-11-30.
 */
// Cucumber creates a new ApiSteps object for every scenario, so the fields below (the ids and
// the last response) never leak from one scenario to the next.
//
// Logins: the When steps log in as admin (who may do everything) unless a scenario says
// "Given I am not logged in" or "Given I am logged in as ...". The Given steps that create
// data always use admin.
//
// Names in curly brackets in a path or body, like "/api/products/{Laptop}", are replaced by the
// id of the product or category with that name, created in a Given step.
public class ApiSteps {

    // {Name}: a letter, then letters, digits or spaces. JSON objects like {"name": ...} don't
    // match, because they start with a quote.
    private static final Pattern ID_PLACEHOLDER = Pattern.compile("\\{([A-Za-z][\\w ]*)}");

    @LocalServerPort
    private int port;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private TagRepository tagRepository;

    @Autowired
    private CategoryRepository categoryRepository;

    // The demo users from SecurityConfig
    private static final Map<String, String> PASSWORDS =
            Map.of("admin", "admin123", "user", "user123");

    private final Map<String, Long> ids = new HashMap<>();   // name -> id

    // The login for the When steps: null means not logged in
    private String username = "admin";
    private String password = "admin123";

    // The last response
    private int status;
    private String body;
    private HttpHeaders headers;

    // A hook: runs before every scenario
    @Before
    public void startWithAnEmptyDatabase() {
        productRepository.deleteAll();   // products first: they point to tags and categories
        tagRepository.deleteAll();
        categoryRepository.deleteAll();
    }

    // ---------- Given: who is calling ----------

    @Given("I am not logged in")
    public void iAmNotLoggedIn() {
        username = null;
        password = null;
    }

    @Given("I am logged in as {string}")
    public void iAmLoggedInAs(String user) {
        username = user;
        password = PASSWORDS.get(user);
    }

    @Given("I log in as {string} with the password {string}")
    public void iLogInWithThePassword(String user, String secret) {
        username = user;
        password = secret;
    }

    // ---------- Given: create test data through the API ----------

    @Given("these categories exist:")
    public void theseCategoriesExist(DataTable table) {
        for (Map<String, String> row : table.asMaps()) {
            sendAsAdmin("POST", "/api/categories", "{\"name\": \"" + row.get("name") + "\"}");
            assertThat(status).as("create category %s", row.get("name")).isEqualTo(201);
            ids.put(row.get("name"), readId());
        }
    }

    @Given("these products exist:")
    public void theseProductsExist(DataTable table) {
        for (Map<String, String> row : table.asMaps()) {
            String json = """
                    {"name": "%s", "price": %s, "stock": %s, "categoryId": {%s},
                     "description": %s, "tags": %s}"""
                    .formatted(row.get("name"), row.get("price"), row.get("stock"),
                            row.get("category"), quotedOrNull(row.get("description")),
                            tagsJson(row.get("tags")));
            sendAsAdmin("POST", "/api/products", json);
            assertThat(status).as("create product %s", row.get("name")).isEqualTo(201);
            ids.put(row.get("name"), readId());
        }
    }

    // ---------- When: send a request ----------

    @When("I send {word} {string}")
    public void iSend(String method, String path) {
        send(method, path, null, null);
    }

    @When("I send {word} {string} with body:")
    public void iSendWithBody(String method, String path, String docString) {
        send(method, path, docString, MediaType.APPLICATION_JSON_VALUE);
    }

    @When("I send {word} {string} with the header {string} set to {string}")
    public void iSendWithHeader(String method, String path, String header, String value) {
        send(method, path, null, null, username, password, header, value);
    }

    @When("I send {word} {string} as {string} with body:")
    public void iSendAsWithBody(String method, String path, String contentType,
                                String docString) {
        send(method, path, docString, contentType);
    }

    // ---------- Then: check the response ----------

    @Then("the response status is {int}")
    public void theResponseStatusIs(int expected) {
        assertThat(status).as("status, body: %s", body).isEqualTo(expected);
    }

    // The field is a JsonPath without the "$": "name", "errors.price", "[*].name".
    // A list is compared as "a, b, c". Numbers are compared as numbers, so 35.0 equals 35.00.
    @Then("the response field {string} is {string}")
    public void theResponseFieldIs(String field, String expected) {
        Object actual = read(field);
        if (actual instanceof Number number && expected.matches("-?\\d+(\\.\\d+)?")) {
            assertThat(new BigDecimal(number.toString())).as(field)
                    .isEqualByComparingTo(expected);
        } else {
            assertThat(asText(actual)).as(field).isEqualTo(expected);
        }
    }

    @Then("the response field {string} exists")
    public void theResponseFieldExists(String field) {
        assertThat(read(field)).as(field).isNotNull();
    }

    @Then("the response has {int} items")
    public void theResponseHasItems(int expected) {
        assertThat((Integer) read("length()")).isEqualTo(expected);
    }

    @Then("the response content type is {string}")
    public void theResponseContentTypeIs(String expected) {
        assertThat(String.valueOf(headers.getContentType())).startsWith(expected);
    }

    @Then("the response header {string} is {string}")
    public void theResponseHeaderIs(String header, String expected) {
        assertThat(headers.getFirst(header)).as(header).isEqualTo(expected);
    }

    @Then("the response header {string} exists")
    public void theResponseHeaderExists(String header) {
        assertThat(headers.getFirst(header)).as(header).isNotBlank();
    }

    @Then("the response header {string} is missing")
    public void theResponseHeaderIsMissing(String header) {
        assertThat(headers.getFirst(header)).as(header).isNull();
    }

    @Then("the response has a Location header for the new product")
    public void theResponseHasALocationHeader() {
        assertThat(String.valueOf(headers.getLocation())).endsWith("/api/products/" + readId());
    }

    @Then("the response body is empty")
    public void theResponseBodyIsEmpty() {
        assertThat(body).isNullOrEmpty();
    }

    @Then("the response body is {string}")
    public void theResponseBodyIs(String expected) {
        assertThat(body).isEqualTo(expected);
    }

    // ---------- Helpers ----------

    private void send(String method, String path, String requestBody, String contentType) {
        send(method, path, requestBody, contentType, username, password, null, null);
    }

    private void sendAsAdmin(String method, String path, String json) {
        send(method, path, json, MediaType.APPLICATION_JSON_VALUE, "admin", "admin123",
                null, null);
    }

    private void send(String method, String path, String requestBody, String contentType,
                      String user, String secret, String header, String headerValue) {
        RestTestClient client = RestTestClient.bindToServer()
                .baseUrl("http://localhost:" + port)
                .build();
        RestTestClient.RequestBodySpec request =
                client.method(HttpMethod.valueOf(method)).uri(withIds(path));
        if (user != null) {
            request.headers(h -> h.setBasicAuth(user, secret));   // HTTP Basic login
        }
        if (header != null) {
            request.header(header, headerValue);
        }
        RestTestClient.RequestHeadersSpec<?> ready = requestBody == null
                ? request
                : request.contentType(MediaType.parseMediaType(contentType))
                        .body(withIds(requestBody));
        EntityExchangeResult<String> result = ready.exchange().returnResult(String.class);
        status = result.getStatus().value();
        body = result.getResponseBody();
        headers = result.getResponseHeaders();
    }

    // "/api/products/{Laptop}" -> "/api/products/7"
    private String withIds(String text) {
        Matcher matcher = ID_PLACEHOLDER.matcher(text);
        StringBuilder result = new StringBuilder();
        while (matcher.find()) {
            Long id = ids.get(matcher.group(1));
            if (id == null) {
                fail("No product or category called '%s' was created in a Given step",
                        matcher.group(1));
            }
            matcher.appendReplacement(result, String.valueOf(id));
        }
        matcher.appendTail(result);
        return result.toString();
    }

    private Object read(String field) {
        String path = field.startsWith("[") ? "$" + field : "$." + field;
        return JsonPath.read(body, path);
    }

    private long readId() {
        return ((Number) read("id")).longValue();
    }

    private static String asText(Object value) {
        if (value instanceof List<?> list) {
            return list.stream().map(ApiSteps::asText).collect(Collectors.joining(", "));
        }
        return String.valueOf(value);
    }

    // "sale, new" -> ["sale", "new"]; an empty cell -> []
    private static String tagsJson(String tags) {
        if (tags == null || tags.isBlank()) {
            return "[]";
        }
        return Arrays.stream(tags.split(","))
                .map(tag -> "\"" + tag.strip() + "\"")
                .collect(Collectors.joining(", ", "[", "]"));
    }

    private static String quotedOrNull(String text) {
        return text == null ? "null" : "\"" + text + "\"";
    }
}
