# Spring Boot Questions

Short answers to common Spring Boot interview questions. Most answers point to the code of the example app in [`springboot`](../java/springboot). Longer answers on transactions, N+1, bean scopes, Spring's design patterns, startup and resilience are in [Questions.md](Questions.md) (#9, #10, #14 to #16 and #24 to #26). This file links to them instead of repeating them.

- [The example app](#the-example-app)
- [Part 1: Annotations cheat sheet](#part-1-annotations-cheat-sheet)
- [Part 2: Spring core](#part-2-spring-core)
- [Part 3: Spring Boot and configuration](#part-3-spring-boot-and-configuration)
- [Part 4: The web layer](#part-4-the-web-layer)
- [Part 5: Data with JPA](#part-5-data-with-jpa)
- [Part 6: Transactions](#part-6-transactions)
- [Part 7: Testing](#part-7-testing)
- [Part 8: Security basics](#part-8-security-basics)
- [Part 9: Actuator and calling other services](#part-9-actuator-and-calling-other-services)
- [Part 10: What changed in Spring Boot 4](#part-10-what-changed-in-spring-boot-4)
- [Part 11: Integration tests, BDD and Swagger](#part-11-integration-tests-bdd-and-swagger)
- [Part 12: Paging, caching, AOP, background jobs and test doubles](#part-12-paging-caching-aop-background-jobs-and-test-doubles)

---

## The example app

A small products REST API with an H2 database. The code is split into layers, the usual way to organize a Spring Boot app:

| Package | What's inside |
|---|---|
| `springboot` | [JavaSamplesApplication](../java/springboot/JavaSamplesApplication.java): the main class |
| `controller` | [ProductController](../java/springboot/controller/ProductController.java), [CategoryController](../java/springboot/controller/CategoryController.java), [HelloController](../java/springboot/controller/HelloController.java): HTTP only |
| `service` | [ProductService](../java/springboot/service/ProductService.java), [CategoryService](../java/springboot/service/CategoryService.java): business logic and transactions. [TransactionTrapsService](../java/springboot/service/TransactionTrapsService.java) and [InnerTransactionService](../java/springboot/service/InnerTransactionService.java): the `@Transactional` traps |
| `repository` | [ProductRepository](../java/springboot/repository/ProductRepository.java), [CategoryRepository](../java/springboot/repository/CategoryRepository.java), [TagRepository](../java/springboot/repository/TagRepository.java): database access |
| `entity` | [Product](../java/springboot/entity/Product.java), [Category](../java/springboot/entity/Category.java), [ProductDetails](../java/springboot/entity/ProductDetails.java), [Tag](../java/springboot/entity/Tag.java), [ProductStatus](../java/springboot/entity/ProductStatus.java): the tables |
| `dto` | The JSON the API receives and sends, as records |
| `exception` | [GlobalExceptionHandler](../java/springboot/exception/GlobalExceptionHandler.java) and two custom exceptions |
| `config` | [AppProperties](../java/springboot/config/AppProperties.java) (settings), [SampleDataConfig](../java/springboot/config/SampleDataConfig.java) (sample data), [SecurityConfig](../java/springboot/config/SecurityConfig.java) (login and roles), [WebConfig](../java/springboot/config/WebConfig.java) (adds the interceptor), [CacheConfig](../java/springboot/config/CacheConfig.java) (turns on caching) and [OpenApiConfig](../java/springboot/config/OpenApiConfig.java) (Swagger) |
| `web` | [RequestIdFilter](../java/springboot/web/RequestIdFilter.java) (a filter) and [ControllerLoggingInterceptor](../java/springboot/web/ControllerLoggingInterceptor.java) (an interceptor) |
| `aop` | [LogExecutionTime](../java/springboot/aop/LogExecutionTime.java) and [LogExecutionTimeAspect](../java/springboot/aop/LogExecutionTimeAspect.java): log how long a method takes |

A request goes: controller → service → repository → database. Each layer only calls the one below it.

**The tables and their relationships:**

```
categories 1 ──── * products * ──── * tags        (through the join table product_tags)
                       1
                       │
                       1
                product_details
```

- One category has many products: `@OneToMany` / `@ManyToOne`.
- One product has one details row: `@OneToOne`.
- Many products have many tags: `@ManyToMany`, through the join table `product_tags`.

**How to run it.** In IntelliJ, reload Maven, then run `JavaSamplesApplication`. Or from a terminal in the `Java8Samples` folder:

```bash
mvn spring-boot:run
```

- The dev profile is on by default. It adds sample data the first time, prints the SQL and turns on the H2 console.
- The data is saved in the file `~/h2/java-samples.mv.db` in your home folder, so it is still there after a restart. Stop the app and delete that file to start again.
- H2 console: open http://localhost:8080/h2-console and log in with JDBC URL `jdbc:h2:file:~/h2/java-samples`, user name `sa` and no password. You can see the tables, the foreign keys and the join table.
- Swagger UI: open http://localhost:8080/swagger-ui.html to read and try every endpoint.
- Run the tests with `mvn test` (fast tests) or `mvn verify` (also the integration and BDD tests). They use an in-memory database, so they never touch your file. All the test commands are in the [README](../../../README.md#how-to-run-the-tests).

**The endpoints:**

| Request | Answer |
|---|---|
| `GET /hello` | A welcome message from the configuration |
| `GET /api/products` | 200: all products. Add `?name=lap` to search by name |
| `GET /api/products/paged?page=0&size=5&sort=price,desc` | 200: one page of products, sorted. 400 for an unknown sort field |
| `GET /api/products/1` | 200, or 404 if there is no product 1 |
| `POST /api/products` | 201 with a `Location` header, 400 if the body is invalid, 404 if the category doesn't exist |
| `PUT /api/products/1` | 200: replaces the whole product |
| `PATCH /api/products/1/price` | 200: changes only the price |
| `DELETE /api/products/1` | 204: no body |
| `GET /api/categories` | 200: every category with its number of products |
| `POST /api/categories` | 201, or 409 if the name is already used |
| `GET /api/categories/1/products` | 200: the products of category 1, or 404 |
| `GET /swagger-ui.html` | The Swagger UI |
| `GET /v3/api-docs` | The OpenAPI spec as JSON (`/v3/api-docs.yaml` for YAML) |

Reading is open to anyone. Changing data needs a login: `admin` / `admin123` may do everything, and `user` / `user123` may not create categories or delete products (see [Part 8](#part-8-security-basics)).

Try them with curl (`-u` sends the login):

```bash
curl -i http://localhost:8080/api/products
```

```bash
curl -i -u admin:admin123 -X POST http://localhost:8080/api/products -H "Content-Type: application/json" -d '{"name":"Desk Lamp","price":24.99,"stock":7,"categoryId":1,"tags":["home"]}'
```

```bash
curl -i -u admin:admin123 -X PATCH http://localhost:8080/api/products/1/price -H "Content-Type: application/json" -d '{"price":899.00}'
```

```bash
curl -i -u admin:admin123 -X DELETE http://localhost:8080/api/products/1
```

---

## Part 1: Annotations cheat sheet

**Spring core and Spring Boot**

| Annotation | What it does | Where to see it |
|---|---|---|
| `@SpringBootApplication` | `@SpringBootConfiguration` + `@EnableAutoConfiguration` + `@ComponentScan` | JavaSamplesApplication |
| `@Component` | Makes your class a Spring bean, found by scanning | Q3 |
| `@Service`, `@Repository`, `@Controller` | `@Component` with a role name. `@Repository` also translates database errors into Spring's `DataAccessException` | ProductService |
| `@Configuration` + `@Bean` | A class with methods that create beans yourself | SampleDataConfig |
| `@Autowired` | Asks Spring to inject a bean. Not needed on a single constructor | the tests |
| `@Qualifier`, `@Primary` | Pick one bean when several have the same type | Q4 |
| `@Scope` | `singleton` (default), `prototype`, `request`, `session` | Q6 |
| `@Lazy` | Create the bean only when it is first used | Q7 |
| `@PostConstruct`, `@PreDestroy` | Run a method after the bean is ready, or before it is destroyed | Q5 |
| `@EnableCaching` + `@Cacheable`, `@CacheEvict` | Keep a method's answer in a cache, and remove it when the data changes | CacheConfig, ProductService |
| `@Aspect` + `@Around` | Code that runs around many methods (AOP) | LogExecutionTimeAspect |
| `@EnableAsync` + `@Async`, `@EnableScheduling` + `@Scheduled` | Run a method on another thread, or on a timer | Q52 |
| `@Profile` | The bean exists only when that profile is active | SampleDataConfig |
| `@Value` | Inject one setting: `@Value("${spring.application.name}")` | HelloController |
| `@ConfigurationProperties` | Bind a group of settings to a typed class | AppProperties |
| `@ConfigurationPropertiesScan` | Find and register the `@ConfigurationProperties` classes | JavaSamplesApplication |
| `@Validated` | Check a bean's values (here: the settings at startup) | AppProperties |

**Web**

| Annotation | What it does | Where to see it |
|---|---|---|
| `@RestController` | `@Controller` + `@ResponseBody`: return values become the JSON body | ProductController |
| `@RequestMapping` | The base URL for all methods in the class | ProductController |
| `@GetMapping`, `@PostMapping`, `@PutMapping`, `@PatchMapping`, `@DeleteMapping` | Map one HTTP method and path to a Java method | ProductController |
| `@PathVariable` | Reads `{id}` from the path | ProductController |
| `@RequestParam` | Reads `?name=...` from the URL | ProductController |
| `@PageableDefault` | The page size and sort to use when the URL doesn't say | ProductController.getPage |
| `@ParameterObject` | Shows page, size and sort as separate parameters in Swagger | ProductController.getPage |
| `@RequestBody` | Turns the JSON body into an object | ProductController |
| `@ResponseStatus` | The status code when the method returns normally | ProductController.delete |
| `@RestControllerAdvice` + `@ExceptionHandler` | One place that turns exceptions into error answers | GlobalExceptionHandler |
| `@Valid` | Check the object's validation rules before the method runs | ProductController |
| `@Order` | The order of filters (lowest number first) | RequestIdFilter |

**Validation (Jakarta Bean Validation)**

| Annotation | What it does | Where to see it |
|---|---|---|
| `@NotNull` | Not null | ProductRequest |
| `@NotBlank` | Text that is not null, not empty and not only spaces | ProductRequest |
| `@Size(max = 100)` | Length of text, or size of a list | ProductRequest |
| `@Positive`, `@PositiveOrZero` | More than 0, or 0 and more | ProductRequest |
| `@Digits(integer = 8, fraction = 2)` | At most 8 digits before the point and 2 after | ProductRequest |
| `@Email` | A valid email address | AppProperties |

**JPA (entities)**

| Annotation | What it does | Where to see it |
|---|---|---|
| `@Entity` | The class is saved as rows of a table | Product |
| `@Table` (with `@Index`) | The table name, and indexes | Product |
| `@Id` + `@GeneratedValue` | The primary key, created by the database | Product |
| `@Column` | Column rules: `nullable`, `unique`, `length`, `precision`, `scale`, `updatable` | Product, Category.name |
| `@Enumerated(EnumType.STRING)` | Save an enum by its name, not its position | Product.status |
| `@Version` | Optimistic locking | Product.version |
| `@ManyToOne` / `@OneToMany` | Many products in one category | Product.category, Category.products |
| `@OneToOne` | One product, one details row | Product.details |
| `@ManyToMany` | Many products, many tags | Product.tags, Tag.products |
| `@JoinColumn` | The foreign key column | Product.category |
| `@JoinTable` | The join table of a many-to-many | Product.tags |
| `@PrePersist`, `@PreUpdate` | Run a method before the INSERT or UPDATE | Product |
| `@Embeddable` / `@Embedded` | A group of columns in the same table, like an Address | Q22 |
| `@MappedSuperclass` | A parent class whose fields go into each child's table | Q22 |
| `@Transient` | A field that is not saved | Q22 |

**Spring Data and transactions**

| Annotation | What it does | Where to see it |
|---|---|---|
| `@Query` | Write the JPQL (or native SQL) yourself | ProductRepository |
| `@Param` | Link a method parameter to `:name` in the query | ProductRepository |
| `@EntityGraph` | Load these relationships in the same query | ProductRepository |
| `@Modifying` | Needed for an UPDATE or DELETE `@Query` | Q30 |
| `@Transactional` | Run the method in a transaction | ProductService, TransactionTrapsService |

**Security**

| Annotation | What it does | Where to see it |
|---|---|---|
| `@EnableMethodSecurity` | Turns on rules on methods, like `@PreAuthorize` | SecurityConfig |
| `@PreAuthorize("hasRole('ADMIN')")` | Only run the method if the rule is true | ProductService.delete |
| `@WithMockUser`, `@WithAnonymousUser` | Run a test as a logged-in user, or with no login | ProductControllerTest |
| `@SecurityScheme`, `@SecurityRequirement` | Tell Swagger how to log in, and which endpoints need it | OpenApiConfig, ProductController |

**Testing**

| Annotation | What it does | Where to see it |
|---|---|---|
| `@Test` | A JUnit test method | every test |
| `@ExtendWith(MockitoExtension.class)` + `@Mock` + `@InjectMocks` | Plain Mockito: fake dependencies, no Spring | ProductServiceTest |
| `@WebMvcTest` | Start only the web layer, with MockMvc | ProductControllerTest |
| `@MockitoBean` | Put a mock into Spring in place of a real bean | ProductControllerTest |
| `@DataJpaTest` | Start only JPA, with an in-memory database | ProductRepositoryTest |
| `@SpringBootTest` | Start the whole app | TransactionTrapsTest |
| `@AutoConfigureTestDatabase` | Use an in-memory database in place of the real one | TransactionTrapsTest |
| `@ActiveProfiles` | Choose the profiles for the test | TransactionTrapsTest |
| `@ExtendWith(OutputCaptureExtension.class)` | Read what was logged during a test | LogExecutionTimeAspectTest |
| `@SpringBootTest(webEnvironment = RANDOM_PORT)` + `@LocalServerPort` | Start the real server on a free port, and get that port | IntegrationTestBase |
| `@CucumberContextConfiguration` | Tells Cucumber how to start Spring | CucumberSpringConfiguration |
| `@Given`, `@When`, `@Then`, `@Before` | Cucumber step definitions, and a hook that runs before each scenario | ApiSteps |
| `@Suite` + `@IncludeEngines("cucumber")` | Run the .feature files from JUnit | CucumberIT |

**Swagger (OpenAPI)**

| Annotation | What it does | Where to see it |
|---|---|---|
| `@OpenAPIDefinition` | The title, version and server of the API | OpenApiConfig |
| `@Tag` | A group of endpoints in the Swagger UI | ProductController |
| `@Operation` | A one-line summary of an endpoint | ProductController |
| `@ApiResponse` | One possible answer: its status code, description and body | ProductController |
| `@Parameter` | Describes a request parameter | ProductController.getAll |

---

## Part 2: Spring core

### 1. What are IoC and dependency injection?

**Answer:**
- **IoC (Inversion of Control):** your classes don't create the objects they need. The Spring container creates them (the "beans") and connects them.
- **Dependency injection (DI)** is how IoC is done: the container passes the needed objects in, through the constructor, a setter or a field.
- **Why:** classes depend on interfaces, not on how objects are built, so they are easy to change and to test with mocks (see the D in [SolidPrinciples](../java/design/SolidPrinciples.java)).
- **The container:** `ApplicationContext` (it extends `BeanFactory` and adds events, messages and more). Spring Boot creates it in `SpringApplication.run`.

### 2. What are the three ways to inject a dependency, and which is best?

**Answer:**
- **Constructor** (used everywhere in the app): the fields can be `final`, the object is always complete, and a test can just call the constructor with mocks. Best choice. With one constructor, `@Autowired` isn't needed.
- **Setter:** for optional dependencies.
- **Field** (`@Autowired` on a field): short, but the field can't be `final`, and without Spring the fields stay null (a test needs reflection to fill them). Fine in tests (see ProductControllerTest), avoid it in app code.
- More: [Questions.md](Questions.md) #16.

### 3. What is the difference between `@Component` and `@Bean`?

**Answer:**
- **`@Component`** goes on your own class. Spring finds it by scanning the packages. `@Service`, `@Repository` and `@Controller` are `@Component` with a role name.
- **`@Bean`** goes on a method in a `@Configuration` class. You create the object yourself, so it works for classes you can't annotate (from a library) or that need setup code. See [SampleDataConfig](../java/springboot/config/SampleDataConfig.java).
- **`@Repository`** also turns database exceptions into Spring's `DataAccessException`. Spring Data repository interfaces (like ProductRepository) don't need it: Spring Data registers them by itself.

### 4. Two beans have the same type. How does Spring choose?

**Answer:** Injecting by type fails at startup with `NoUniqueBeanDefinitionException`. Fix it with:
- **`@Primary`** on one bean: the default choice.
- **`@Qualifier("name")`** at the injection point: pick a bean by name. It wins over `@Primary`.
- Or inject all of them: `List<PaymentGateway>` or `Map<String, PaymentGateway>` (bean name → bean), the strategy pattern.

```java
@Configuration
class PaymentConfig {
    @Bean @Primary PaymentGateway cardGateway() { return new CardGateway(); }
    @Bean PaymentGateway upiGateway() { return new UpiGateway(); }
}

@Service
class CheckoutService {
    CheckoutService(PaymentGateway gateway,                           // gets cardGateway (@Primary)
                    @Qualifier("upiGateway") PaymentGateway upi) { }  // gets upiGateway
}
```

### 5. What is the bean lifecycle?

**Answer:** For each bean, Spring:
1. Calls the constructor.
2. Injects the dependencies (setters and fields).
3. Calls the `Aware` methods (for example `setApplicationContext`).
4. Runs `BeanPostProcessor` "before" methods.
5. Runs `@PostConstruct` (or `afterPropertiesSet()`, or `@Bean(initMethod = ...)`).
6. Runs `BeanPostProcessor` "after" methods. This is where Spring wraps the bean in a proxy for `@Transactional`, `@Async` or `@Cacheable`.
7. The bean is ready to use.
8. When the app stops: `@PreDestroy` (or `destroy()`). Prototype beans never get this call.

```java
@Component
class PriceCache {
    @PostConstruct void load() { /* fill the cache once, after injection */ }
    @PreDestroy void clear() { /* free resources when the app stops */ }
}
```

### 6. What are bean scopes?

**Answer:** `singleton` (the default: one object for the whole app), `prototype` (a new object every time), and for web apps `request`, `session` and `application`. Set it with `@Scope("prototype")`. A prototype bean injected into a singleton is created only once: use `ObjectProvider<T>` to get a new one each time. More: [Questions.md](Questions.md) #16.

### 7. What is a circular dependency, and how do you fix it?

**Answer:**
- A needs B, and B needs A. With constructor injection, Spring can't create either one first, so startup fails with `BeanCurrentlyInCreationException`. Spring Boot also refuses field and setter cycles by default (`spring.main.allow-circular-references=false`).
- **Best fix:** change the design. Move the shared part into a third bean that both use, or use events.
- **Quick fix:** `@Lazy` on one constructor parameter. Spring injects a proxy and creates the real bean on first use.
- Finding cycles at startup is one more reason to prefer constructor injection.

### 8. Are singleton beans thread-safe?

**Answer:** No, not by themselves. One object serves every request at the same time. They are safe when they are **stateless**: only `final` fields holding other beans, like ProductService. Never keep request data (a counter, a list, the current user) in a field of a singleton. Use local variables, method parameters or the database.

---

## Part 3: Spring Boot and configuration

### 9. What does Spring Boot add to Spring?

**Answer:**
- **Starters:** one dependency brings a tested set of libraries, like `spring-boot-starter-data-jpa` (see [pom.xml](../../../pom.xml)).
- **Auto-configuration:** it creates the usual beans for you, based on what is on the classpath. H2 on the classpath → a `DataSource`. Your own bean always wins (`@ConditionalOnMissingBean`).
- **An embedded server** (Tomcat), so the app is one runnable jar.
- **Configuration in `application.yml`**, profiles, Actuator and test support.
- What happens at startup: [Questions.md](Questions.md) #25.

### 10. `@Value` or `@ConfigurationProperties`?

**Answer:**
- **`@Value("${spring.application.name}")`:** one value at a time, by its full name. Fine for one or two values. See [HelloController](../java/springboot/controller/HelloController.java).
- **`@ConfigurationProperties(prefix = "app")`:** a whole group as one typed object. It supports "relaxed binding" (`app.welcome-message` fills `welcomeMessage`) and `@Validated` checks at startup. Better for groups of settings. See [AppProperties](../java/springboot/config/AppProperties.java).
- Never put real passwords or keys in `application.yml`: pass them as environment variables, or read them from a secrets store.

### 11. How do profiles work in this app?

**Answer:**
- `application.yml` has the settings for every profile. `application-dev.yml` is added on top when the `dev` profile is active, and its values win.
- `spring.profiles.default: dev` makes dev the profile when none is chosen. Choose another with `--spring.profiles.active=prod` or the `SPRING_PROFILES_ACTIVE` environment variable.
- `@Profile("dev")` on a bean: the bean exists only in that profile. That's how the sample data loader in SampleDataConfig is skipped in tests.
- See it: `GET /hello` shows the dev message.

### 12. Which setting wins when it is set in several places?

**Answer:** From strongest to weakest (the main ones):
1. Command-line arguments: `--server.port=9090`
2. Java system properties: `-Dserver.port=9090`
3. Environment variables: `SERVER_PORT=9090`
4. `application-{profile}.yml`
5. `application.yml`
6. The defaults in the code

Files outside the jar win over files inside it, so you can change settings without building again.

---

## Part 4: The web layer

### 13. What happens when a request reaches Spring MVC?

**Answer:**
1. Tomcat gives the request to the **filters** (servlet level: logging, security, CORS).
2. **`DispatcherServlet`** (the front controller) asks the `HandlerMapping` which controller method matches the URL and HTTP method.
3. **Interceptors** run their `preHandle` method.
4. The `HandlerAdapter` calls the controller method. Argument resolvers fill `@PathVariable`, `@RequestParam` and `@RequestBody`, and `@Valid` runs here.
5. The return value is turned into JSON by an `HttpMessageConverter` (Jackson).
6. If an exception is thrown, the `@RestControllerAdvice` turns it into an error answer.

### 14. What is the difference between a filter and an interceptor?

**Answer:**
- **Filter** (`jakarta.servlet.Filter`, or Spring's `OncePerRequestFilter`): runs before `DispatcherServlet`, for every request, even ones that don't reach a controller. Use it for security, CORS, request ids and logging.
- **Interceptor** (`HandlerInterceptor`): runs inside Spring MVC, before and after the controller method, and knows which method was chosen. Use it for checks that depend on the controller.
- **AOP aspect:** wraps method calls on any bean, not only web requests.
- **In this app:** [RequestIdFilter](../java/springboot/web/RequestIdFilter.java) gives every request an id (the `X-Request-Id` header, and in every log line). [ControllerLoggingInterceptor](../java/springboot/web/ControllerLoggingInterceptor.java) names the controller method in the `X-Handled-By` header, only for `/api/**`. A request that a URL rule in `SecurityConfig` rejects gets the id, but never reaches the interceptor. A 403 from `@PreAuthorize` comes later, from the service, so the interceptor has already run. See [FilterAndInterceptorIT](../../test/java/springboot/it/FilterAndInterceptorIT.java).
- **The order:** request → filters (RequestIdFilter, then Spring Security) → `DispatcherServlet` → interceptor `preHandle` → controller → `postHandle` → `afterCompletion`.

### 15. `@Controller` vs `@RestController`, and `@PathVariable` vs `@RequestParam` vs `@RequestBody`?

**Answer:**
- `@Controller` returns the name of a web page (a view). `@RestController` = `@Controller` + `@ResponseBody`: it returns data, as JSON.
- **`@PathVariable`:** part of the path, to identify the item: `/api/products/{id}`.
- **`@RequestParam`:** after `?`, for filters, search and paging: `/api/products?name=lap`.
- **`@RequestBody`:** the JSON body, for POST, PUT and PATCH.
- **`ResponseEntity`:** when you need to choose the status and headers, like 201 with a `Location` header in ProductController.create.

### 16. Which HTTP status codes should a REST API return?

**Answer:**

| Code | When | In this app |
|---|---|---|
| 200 OK | A successful GET, PUT or PATCH | GET, PUT, PATCH |
| 201 Created | Something new was created; add a `Location` header with its URL | POST |
| 204 No Content | Success, and there is nothing to send back | DELETE |
| 400 Bad Request | Broken validation rules, bad JSON, a wrong type in the URL | GlobalExceptionHandler |
| 401 Unauthorized | Not logged in, or a wrong password | SecurityConfig |
| 403 Forbidden | Logged in, but not allowed | SecurityConfig, `@PreAuthorize` |
| 404 Not Found | The item doesn't exist | ResourceNotFoundException |
| 405 Method Not Allowed | Wrong HTTP method for this URL | Spring does it |
| 409 Conflict | Clashes with saved data: a duplicate name, or an `@Version` conflict | DuplicateResourceException |
| 415 Unsupported Media Type | The body isn't JSON | Spring does it |
| 500 Internal Server Error | A bug or an unexpected failure | GlobalExceptionHandler |

### 17. PUT vs PATCH vs POST?

**Answer:**
- **POST** creates a new item. Not idempotent: sending it twice creates two items.
- **PUT** replaces the whole item. Idempotent: sending the same PUT twice gives the same result. Fields you leave out are reset. See `PUT /api/products/{id}`.
- **PATCH** changes only some fields. See `PATCH /api/products/{id}/price`.
- **Idempotent** means doing it again changes nothing more. GET, PUT and DELETE are idempotent; POST is not, so payment APIs add an idempotency key ([Questions.md](Questions.md) Part 2, design 5).

### 18. How do you check the input and return clean errors?

**Answer:**
- Put rules on the request DTO (`@NotBlank`, `@Positive`, ...) and `@Valid` on the controller parameter. If a rule is broken, the method doesn't run, and Spring throws `MethodArgumentNotValidException`.
- One `@RestControllerAdvice` class turns exceptions into answers, so controllers have no try/catch. See [GlobalExceptionHandler](../java/springboot/exception/GlobalExceptionHandler.java).
- Answers use **ProblemDetail** (the RFC 9457 standard) with `Content-Type: application/problem+json`:

```json
{"detail": "Some fields are not valid.", "status": 400, "title": "Bad Request",
 "errors": {"name": "must not be blank", "price": "must be greater than 0"}}
```

- Never send the stack trace to the client: log it, and send a short message.

### 19. `@Valid` vs `@Validated`?

**Answer:**
- **`@Valid`** (Jakarta standard): validate this object, and the objects inside it. Used on `@RequestBody` parameters.
- **`@Validated`** (Spring): turns on validation for a Spring bean, for example method parameters in a service, or a `@ConfigurationProperties` class (see AppProperties). It also supports validation groups.

### 20. Why use DTOs instead of returning entities?

**Answer:**
- The API stays the same when the table changes, and you choose exactly which fields go out.
- Clients can't set fields they shouldn't, like `id` or `version`.
- Two-way relationships would make Jackson loop forever (product → category → products → product ...).
- Lazy fields fail after the transaction ends (`LazyInitializationException`).
- See [ProductRequest](../java/springboot/dto/ProductRequest.java) and [ProductResponse](../java/springboot/dto/ProductResponse.java). Records are a good fit: short and immutable.

---

## Part 5: Data with JPA

### 21. JPA vs Hibernate vs Spring Data JPA?

**Answer:**
- **JPA** (Jakarta Persistence): the standard, a set of interfaces and annotations (`@Entity`, `EntityManager`).
- **Hibernate:** the most used implementation of JPA. It writes the SQL.
- **Spring Data JPA:** a layer on top. You write a repository interface, and it writes the class, with `save`, `findById` and queries from method names.

### 22. Which relationships does the app use, and how is each one built?

**Answer:**

| Relationship | Fields | Foreign key | Default fetch | Notes |
|---|---|---|---|---|
| Many-to-one | `Product.category` (`@ManyToOne` + `@JoinColumn`) | `products.category_id` | EAGER, so we set LAZY | The owning side: it has the foreign key |
| One-to-many | `Category.products` (`@OneToMany(mappedBy = "category")`) | (none, it reuses `category_id`) | LAZY | The inverse side: a read-only view |
| One-to-one | `Product.details` (`@OneToOne` + `@JoinColumn(unique = true)`) | `products.details_id` | EAGER, so we set LAZY | One-way, with cascade and orphanRemoval |
| Many-to-many | `Product.tags` (`@ManyToMany` + `@JoinTable`) and `Tag.products` (`mappedBy`) | in the join table `product_tags` | LAZY | Product owns it; a `Set`, not a `List` |

**Why the one-to-one is one-way:** in Hibernate, the `mappedBy` side of a one-to-one is always loaded at once, even with LAZY, because Hibernate must check whether a row exists.

Other mappings to know (not used in the app):
- **`@Embeddable` / `@Embedded`:** a value object whose fields become columns in the same table, like an `Address` with `street` and `city`. No table and no id of its own.
- **`@MappedSuperclass`:** a parent class, like `BaseEntity` with `id` and `createdAt`, whose fields are copied into each child's table.
- **`@Transient`:** a field that is not saved, like a calculated total.

The relationships are tested in [ProductRepositoryTest](../../test/java/springboot/repository/ProductRepositoryTest.java).

### 23. What are the owning side and `mappedBy`?

**Answer:**
- In a two-way relationship, both classes have a field, but there is only one foreign key. The **owning side** is the field that controls it: `Product.category` (it has the `@JoinColumn`). Only changes to the owning side are saved.
- The other side says **`mappedBy = "category"`**: "I'm a mirror of Product.category". Adding a product to `Category.products` alone saves nothing.
- In a one-to-many, the "many" side (`@ManyToOne`) is always the owner.
- **Helper methods** like `Category.addProduct` and `Product.addTag` change both sides together, so the objects in memory match the database. They have a cost: adding to or removing from a lazy list or set can load the whole list from the database, so `ProductService` moves a product only when its category really changes, and `Product.replaceTags` changes only the tags that differ.

### 24. Lazy vs eager loading?

**Answer:**
- **EAGER:** load the related data at once, every time. **LAZY:** load it when it is first used. Hibernate puts a proxy (a stand-in object) in the field until then.
- Defaults: `@ManyToOne` and `@OneToOne` are EAGER; `@OneToMany` and `@ManyToMany` are LAZY. Best practice: make everything LAZY, and load what each query needs with `JOIN FETCH` or `@EntityGraph`.
- **`LazyInitializationException`:** you used a lazy field after the transaction (and the session) had closed. Fix it by loading the data in the query, or by building the DTO inside the transaction, as ProductService does.

### 25. What is the N+1 problem, and how does the app avoid it?

**Answer:** Loading N products takes 1 query; reading each product's lazy category, details and tags then runs more queries for every product. The app loads everything in one query with joins, in two ways (see [ProductRepository](../java/springboot/repository/ProductRepository.java)):
- **`@EntityGraph(attributePaths = {"category", "details", "tags"})`** on the derived queries.
- **`join fetch`** in the JPQL query `findByCategoryIdWithDetails`.

Start the app and call `GET /api/products`: the log shows one SELECT with joins. More: [Questions.md](Questions.md) #15.

### 26. What do cascade and `orphanRemoval` do?

**Answer:**
- **Cascade:** repeat an operation on the related objects. `CascadeType.ALL` on `Product.details`: saving or deleting a product also saves or deletes its details.
- **`orphanRemoval = true`:** a child that is removed from its parent (set to null, or replaced) is deleted. In the app, replacing a product's details deletes the old row.
- **Where to use it:** only for children that belong to one parent (details, order lines). Never use REMOVE (or ALL) on `@ManyToOne` or `@ManyToMany`: deleting a product must not delete its category or its shared tags.

### 27. What is dirty checking?

**Answer:** An entity loaded in a transaction is "managed": Hibernate remembers how it looked. When the transaction ends, it compares, and writes an UPDATE for each changed entity. So in `ProductService.update` there is no `save()` call: changing the fields is enough. `flush()` only runs the waiting SQL earlier, here so the answer shows the new version.

### 28. What is optimistic locking (`@Version`)?

**Answer:**
- `Product.version` goes up by 1 on every update. Each UPDATE has `WHERE id = ? AND version = ?`.
- If another transaction saved the row in the meantime, no row matches. Hibernate throws an optimistic lock exception, Spring turns it into `OptimisticLockingFailureException`, and GlobalExceptionHandler answers 409.
- **In this app it only catches two requests that run at the same time.** The client doesn't send the version, and the service loads the newest row before changing it, so a PUT based on an old copy still overwrites. To stop that, a real API makes the client send back the version it read (or an `ETag` with an `If-Match` header), and answers 409 when it doesn't match.
- Good when conflicts are rare: no locks are held. **Pessimistic locking** (`SELECT ... FOR UPDATE`) locks the row instead. More: [Questions.md](Questions.md) #10.
- See it: PUT or PATCH a product and watch `version` go up.

### 29. How should entities implement `equals` and `hashCode`?

**Answer:**
- Use a **business key** that is unique and never changes, like `Tag.name`. Don't use the generated id: it is null before the save, so the hash code changes after the save and a `HashSet` loses the object.
- Or don't override them at all, like `Product`. Inside one transaction, Hibernate gives one object per row, so "same object" works.
- Use `instanceof` and getters (not `getClass()` and fields), because Hibernate proxies are subclasses whose fields are empty.
- Don't use Lombok's `@Data` on entities: its `equals`, `hashCode` and `toString` use every field, including lazy relationships.

### 30. Derived queries vs `@Query`?

**Answer:**
- **Derived query:** Spring Data writes the query from the method name: `findByNameContainingIgnoreCaseOrderByNameAsc(text)`, `existsByNameIgnoreCase(name)`, `findByName(name)`. Good for simple queries.
- **`@Query` with JPQL:** for joins, `join fetch`, grouping and DTOs. JPQL uses class and field names, not table and column names. See `CategoryRepository.findAllWithProductCount`, which builds `CategoryResponse` objects with `select new`.
- **Native SQL:** `@Query(value = "select * from products where ...", nativeQuery = true)` for database-specific SQL.
- **`@Modifying`:** needed for an UPDATE or DELETE query. The query runs straight in the database: objects already loaded keep their old values, and `@Version` doesn't go up. `clearAutomatically = true` forgets the loaded objects afterwards:

```java
@Modifying(clearAutomatically = true)
@Query("update Product p set p.status = 'DISCONTINUED' where p.stock = 0")
int discontinueEmptyProducts();
```

### 31. What is Open Session in View, and why is it off?

**Answer:** With `spring.jpa.open-in-view=true` (Spring Boot's default, with a warning in the log), the database session stays open until the web response is written, so lazy loading works in controllers. It hides N+1 problems and holds a database connection for the whole request. The app sets it to `false` in [application.yml](application.yml) and builds DTOs inside the service's transaction instead.

### 32. `ddl-auto` vs Flyway, and an H2 file vs H2 in memory?

**Answer:**
- **`spring.jpa.hibernate.ddl-auto`:** `create-drop` (create at start, drop at the end), `create`, `update` (add missing tables and columns, never delete), `validate` (only check), `none`. The app uses `update`, so the data stays.
- **Flyway or Liquibase:** versioned SQL scripts (`V1__create_products.sql`) that run in order, are saved in git and run the same way everywhere. Real projects use them, with `ddl-auto=validate`.
- **`update` can't change existing columns.** For example, H2 stores `Product.status` as an ENUM column: a new enum value would need a manual change.
- **H2 in memory** (`jdbc:h2:mem:test`): gone when the app stops. Used by the tests. **H2 file** (`jdbc:h2:file:~/h2/java-samples`): kept on disk. Used by the app.

---

## Part 6: Transactions

### 33. How does `@Transactional` work, and what are the traps?

**Answer:** Spring wraps the bean in a **proxy**. When another bean calls a method, the proxy starts a transaction, calls the real method, and then commits, or rolls back if an unchecked exception came out. Every case except the last is shown in [TransactionTrapsService](../java/springboot/service/TransactionTrapsService.java) and proven in [TransactionTrapsTest](../../test/java/springboot/service/TransactionTrapsTest.java):

| Case | Result |
|---|---|
| An unchecked exception (`RuntimeException`) | Rolled back |
| A checked exception (`IOException`) | **Committed** (fix: `rollbackFor = Exception.class`) |
| The exception is caught inside the method | **Committed** (fix: rethrow it) |
| A call from the same class (`this.method()`) | **No transaction** (fix: call it through another bean) |
| An inner `REQUIRES_NEW` method saves, then the outer method fails | The inner save is **kept**; the outer one is rolled back |
| An inner `REQUIRED` method throws, and the outer method catches it | **Nothing is saved**: the transaction is rollback-only, so Spring throws `UnexpectedRollbackException` |
| A `private` method | **No transaction** (a proxy can't override it; not in the code) |

More: [Questions.md](Questions.md) #14.

### 34. What does `@Transactional(readOnly = true)` do?

**Answer:** It tells Hibernate the transaction will only read, so it skips dirty checking (no snapshots to compare), and the database can optimize too. The services put it on the class, and put plain `@Transactional` on the methods that write. A method's own annotation wins over the class's.

### 35. What are propagation and isolation?

**Answer:**
- **Propagation:** what happens when a transactional method calls another one. `REQUIRED` (the default) joins the current transaction. `REQUIRES_NEW` pauses it and starts a separate one that commits on its own, for example for an audit log. It needs a second database connection, so heavy use can empty the connection pool. See [InnerTransactionService](../java/springboot/service/InnerTransactionService.java).
- **Isolation:** how much one transaction sees of others that are still running (`READ_COMMITTED`, `REPEATABLE_READ`, ...). More: [Questions.md](Questions.md) #9.

---

## Part 7: Testing

### 36. Which kind of test should you write, and with which annotation?

**Answer:** Many fast unit tests, fewer slice tests, and a few full tests (the "test pyramid"):

| Test | Annotation | What starts | Example |
|---|---|---|---|
| Unit | `@ExtendWith(MockitoExtension.class)` | Nothing: plain Java with mocks | [ProductServiceTest](../../test/java/springboot/service/ProductServiceTest.java) |
| Web slice | `@WebMvcTest` | Controllers, advice, JSON, validation | [ProductControllerTest](../../test/java/springboot/controller/ProductControllerTest.java) |
| JPA slice | `@DataJpaTest` | Entities, repositories, in-memory database | [ProductRepositoryTest](../../test/java/springboot/repository/ProductRepositoryTest.java) |
| Full | `@SpringBootTest` | The whole app | [TransactionTrapsTest](../../test/java/springboot/service/TransactionTrapsTest.java) |
| Integration | `@SpringBootTest(webEnvironment = RANDOM_PORT)` | The whole app on a real port, called over HTTP | [ProductApiIT](../../test/java/springboot/it/ProductApiIT.java) |
| BDD | Cucumber, with `.feature` files | The whole app on a real port, called over HTTP | [products.feature](../../test/resources/features/products.feature), [categories.feature](../../test/resources/features/categories.feature), [security.feature](../../test/resources/features/security.feature) and [app.feature](../../test/resources/features/app.feature) |

A slice test starts only part of the app, so it is faster than `@SpringBootTest` and fails for clearer reasons.

### 37. `@Mock` vs `@MockitoBean`?

**Answer:**
- **`@Mock`** (Mockito): a mock in a plain unit test, with no Spring. `@InjectMocks` creates the class under test and passes the mocks in.
- **`@MockitoBean`** (Spring): puts a mock into the Spring context in place of the real bean, for slice or full tests. It replaces `@MockBean`, which Spring Boot 4 removed.

### 38. How do the tests avoid changing the real database?

**Answer:**
- `@DataJpaTest` uses an in-memory database in place of the file, and rolls back every test.
- `@SpringBootTest` + `@AutoConfigureTestDatabase` also swaps in an in-memory database. `@ActiveProfiles("test")` switches off the dev profile, so no sample data is loaded.
- So `mvn test` never touches `~/h2/java-samples.mv.db`.

---

## Part 8: Security basics

The app uses Spring Security with HTTP Basic and two demo users: `admin` / `admin123` (role ADMIN) and `user` / `user123` (role USER). See [SecurityConfig](../java/springboot/config/SecurityConfig.java), and the tests in [SecurityIT](../../test/java/springboot/it/SecurityIT.java) and [security.feature](../../test/resources/features/security.feature).

| Who | May do |
|---|---|
| Anyone, no login | Read: every GET under `/api`, plus `/hello`, Swagger and the H2 console |
| `user` (USER) | Also create and change products |
| `admin` (ADMIN) | Everything, also create categories and delete products |

### 39. Authentication vs authorization, and 401 vs 403?

**Answer:**
- **Authentication:** who are you? (a password, a token). Fails with **401 Unauthorized**.
- **Authorization:** are you allowed to do this? (roles, permissions). Fails with **403 Forbidden**.
- So: no token or a bad token → 401. A valid token without the ADMIN role → 403.

### 40. How does a JWT work?

**Answer:**
- A JWT (JSON Web Token) has three parts: `header.payload.signature`, each Base64URL-encoded. The payload has "claims": who the user is (`sub`), the roles, and when it expires (`exp`).
- The server **signs** it, so nobody can change it without the key. It is **not encrypted**: anyone can read the payload, so never put secrets in it.
- The client sends it in every request: `Authorization: Bearer <token>`. The server checks the signature and the expiry, with no session to look up (stateless).
- Keep access tokens short-lived (minutes), and use a refresh token to get a new one. Logging out is hard, because a token stays valid until it expires.

### 41. What are OAuth2 and OpenID Connect?

**Answer:**
- **OAuth2:** lets an app act for a user without getting the user's password. An authorization server (like Keycloak, Okta or Google) gives out access tokens.
- Two flows to know: **authorization code + PKCE** (a user logs in through a browser or mobile app) and **client credentials** (one service calls another, with no user).
- **OpenID Connect (OIDC):** a layer on OAuth2 for login. It adds an ID token that says who the user is.
- In Spring Boot, a service that checks tokens is a "resource server" (`spring-boot-starter-security-oauth2-resource-server` in Spring Boot 4).

### 42. How does Spring Security work?

**Answer:**
- It is a chain of servlet **filters** that runs before `DispatcherServlet`. Each filter does one job: read the token, check it, check the roles, handle errors.
- You configure it with a `SecurityFilterChain` bean: which URLs are open and which need which role. Spring Security 7 accepts only the lambda style (`http.authorizeHttpRequests(auth -> ...)`).
- The logged-in user is kept in the `SecurityContextHolder` (a `ThreadLocal`). Method rules: `@PreAuthorize("hasRole('ADMIN')")`.
- Passwords are stored as hashes made with BCrypt or Argon2, never as plain text.
- **In this app:** two kinds of rule. A **URL rule** in `SecurityConfig` (POST `/api/categories` needs ADMIN) is checked by a filter, before Spring MVC. A **method rule** (`@PreAuthorize` on `ProductService.delete`) is checked by a proxy around the service, like `@Transactional`. Errors from the filters never reach `@RestControllerAdvice`, so SecurityConfig writes its own 401 and 403 answers. Sessions are STATELESS: the client sends its login with every request. CSRF is off because every change is a JSON POST, PUT, PATCH or DELETE, which a form on another site can't send. (Sending the login in a header is not the reason: after its login pop-up, a browser sends HTTP Basic by itself, just like a cookie.)

---

## Part 9: Actuator and calling other services

### 43. What is Spring Boot Actuator?

**Answer:**
- A starter (`spring-boot-starter-actuator`) that adds endpoints to check and manage a running app: `/actuator/health`, `/actuator/info`, `/actuator/metrics`, `/actuator/loggers` (change a log level while the app runs) and more.
- Kubernetes uses the health groups: **liveness** (is the app alive, or should it be restarted?) and **readiness** (can it take traffic now?).
- Only `health` is exposed over HTTP by default. Expose only what you need, and never expose everything (`*`) on a public port: some endpoints show settings and internals.

### 44. How do you call another service from Spring Boot?

**Answer:**
- **`RestClient`:** the current choice for blocking calls, with a fluent API: `restClient.get().uri("/stock/{id}", id).retrieve().body(Stock.class)`.
- **HTTP interfaces** (`@HttpExchange` / `@GetExchange` on an interface): Spring writes the client for you, like Feign.
- **`WebClient`:** non-blocking, for reactive (WebFlux) apps.
- **`RestTemplate`:** the old client. It is deprecated for removal since Spring Framework 7.1, the version this project uses.
- **Always set timeouts** (connect and read), or one slow service can block all your threads.
- **Retry** only calls that are safe to repeat, with a growing wait between tries: Spring Framework 7 has `@Retryable`, turned on with `@EnableResilientMethods`. For circuit breakers, use Resilience4j. More: [Questions.md](Questions.md) #4 and #26.

---

## Part 10: What changed in Spring Boot 4

### 45. What changed in Spring Boot 4?

**Answer:** Spring Boot 4 (November 2025) is built on Spring Framework 7. This project uses 4.2.0.
- **Java 17 or newer** (as in Boot 3), and Jakarta EE 11: Servlet 6.1 (Tomcat 11), JPA 3.2 with Hibernate 7.
- **Smaller modules and starters.** The web starter is now `spring-boot-starter-webmvc` (`spring-boot-starter-web` is deprecated), and `spring-boot-starter-aop` is now `spring-boot-starter-aspectj`. Each feature has its own test starter, like `spring-boot-starter-webmvc-test` and `spring-boot-starter-data-jpa-test`, and the H2 console is its own module (`spring-boot-h2console`).
- **`@MockBean` and `@SpyBean` are removed:** use `@MockitoBean` and `@MockitoSpyBean`.
- **Jackson 3** is the default for JSON (packages `tools.jackson`), and **JUnit 6** for tests.
- **`RestTemplate` is deprecated for removal** since Spring Framework 7.1 (Spring Boot 4.2): use `RestClient`, or an HTTP interface.
- **Retry and concurrency limits are built in:** `@Retryable` and `@ConcurrencyLimit` in Spring Framework 7.
- **API versioning:** `@GetMapping(path = "/products", version = "2")`. The `spring.mvc.apiversion.use.*` settings choose where the client sends the version, for example a header.
- **Null safety** with JSpecify annotations (`@Nullable`, `@NullMarked`) across Spring.
- **Undertow is no longer supported** as the embedded server. Tomcat and Jetty are.

---

## Part 11: Integration tests, BDD and Swagger

### 46. What is the difference between unit, integration and BDD tests?

**Answer:**
- **Unit test:** checks one class on its own, with mocks for everything it uses. Very fast. See [ProductServiceTest](../../test/java/springboot/service/ProductServiceTest.java).
- **Integration test (IT):** checks that the parts work together for real: HTTP → controller → service → repository → database, and back as JSON. Slower, but it finds the bugs between the parts: wrong URLs, JSON names, status codes, queries. See [ProductApiIT](../../test/java/springboot/it/ProductApiIT.java), which checks every endpoint and every error answer.
- **BDD test:** a test written as an example in plain English, with Given / When / Then, so testers and business people can read it and agree on it. Cucumber runs it. See [products.feature](../../test/resources/features/products.feature), [categories.feature](../../test/resources/features/categories.feature), [security.feature](../../test/resources/features/security.feature) and [app.feature](../../test/resources/features/app.feature).
- By convention, integration test classes end in `IT`. The Maven Failsafe plugin runs them in `mvn verify`; the Surefire plugin runs the classes that end in `Test` in `mvn test`.

### 47. How does Cucumber work?

**Answer:**
- A `.feature` file has scenarios written in **Gherkin**: `Given` (the starting data), `When` (the action), `Then` (the expected result). `Background` runs before every scenario in the file, and a `Scenario Outline` runs once for each row of its `Examples` table.
- Each line is matched to a Java method, a **step definition**, by its text: `@When("I send {word} {string}")` matches `When I send GET "/api/products"`. `{word}`, `{string}` and `{int}` are the parts that change.
- `cucumber-spring` starts Spring once (see [CucumberSpringConfiguration](../../test/java/springboot/bdd/CucumberSpringConfiguration.java)) and creates a new step object for each scenario, so scenarios don't share data.
- Keep the steps general and reusable, like the ones in [ApiSteps](../../test/java/springboot/bdd/ApiSteps.java): then a new scenario needs no new Java code.

### 48. What are OpenAPI and Swagger?

**Answer:**
- **OpenAPI** is the standard format (YAML or JSON) that describes a REST API: every URL, method, parameter, request body, answer and status code. **Swagger** is the older name, and the name of the tools around it, like the Swagger UI.
- **Code first** (this app): springdoc reads the controllers and writes the spec at startup. `@Tag`, `@Operation` and `@ApiResponse` add descriptions. **Spec first:** you write the spec, then generate the code from it.
- **Why:** other teams can read the API, try it in the Swagger UI, and generate a client from the spec. The spec is saved in [openapi.yaml](../../../openapi.yaml).
- Turn the Swagger UI off in production if the API is private: `springdoc.swagger-ui.enabled=false`.

---

## Part 12: Paging, caching, AOP, background jobs and test doubles

### 49. How do you page and sort a list in Spring Data?

**Answer:**
- The controller takes a `Pageable`, and Spring fills it from `?page=0&size=5&sort=price,desc` (pages start at 0). `@PageableDefault` sets the values when the URL leaves them out. In code: `PageRequest.of(0, 5, Sort.by("name"))`.
- The repository method takes the `Pageable` and returns a `Page`. Spring Data adds the limit and offset, and runs a second query that counts all the rows (for `totalElements` and `totalPages`).
- **Page vs Slice:** a `Page` knows the total, so it needs the count query. A `Slice` only knows whether there is a next page (it reads one extra row), so it is cheaper for "load more" lists.
- **Return a `PagedModel`, not the `Page` itself:** its JSON shape is stable (`content` plus `page`), and Spring Data warns when you send a `Page` as JSON.
- **Traps:** paging with a `join fetch` of a collection makes Hibernate load every row and page in memory (warning HHH90003004), so fetch only single-value fields and batch-load the collections. Limit the biggest page size (`spring.data.web.pageable.max-page-size`). A large `OFFSET` is slow; keyset paging is faster ([Databases.md](Databases.md), Part 3 #4).
- See the code: `GET /api/products/paged` in [ProductController](../java/springboot/controller/ProductController.java) and `findAll(Pageable)` in [ProductRepository](../java/springboot/repository/ProductRepository.java).

### 50. How does caching work in Spring Boot?

**Answer:**
- `@EnableCaching` turns it on ([CacheConfig](../java/springboot/config/CacheConfig.java)). `@Cacheable(cacheNames = "products", key = "#id")` runs the method once per id and keeps the answer; the next calls return the kept answer without running the method.
- `@CacheEvict` removes an entry when the data changes (update, delete). `@CachePut` always runs the method and puts the new answer in the cache.
- It works through a proxy, like `@Transactional`: calls from the same class skip the cache.
- With no cache library, Spring Boot keeps a simple map in memory: no size limit and no expiry. Use Caffeine for limits and expiry in one server, or Redis to share one cache between many servers ([Questions.md](Questions.md) #8).
- Cache DTOs, not entities. Writes that skip the service (like SQL run straight on the database) also skip `@CacheEvict`, and the cache keeps old data.
- See the code: `findById`, `update`, `updatePrice` and `delete` in [ProductService](../java/springboot/service/ProductService.java), and [ProductCacheTest](../../test/java/springboot/service/ProductCacheTest.java).

### 51. What is AOP, and how does Spring use it?

**Answer:**
- AOP (aspect-oriented programming) puts code that many methods need (logging, timing, security, transactions) in one place, instead of copying it into every method.
- **Aspect:** the class with that code. **Advice:** the method that runs: `@Before`, `@After`, `@AfterReturning`, `@AfterThrowing` or `@Around` (before and after). **Pointcut:** which methods it applies to, like `@annotation(springboot.aop.LogExecutionTime)` or `execution(* springboot.service.*.*(..))`. **Join point:** one call of one of those methods.
- Spring AOP wraps the bean in a proxy at run time: a JDK dynamic proxy for an interface, or a CGLIB subclass (Spring Boot's default). So it has the same traps as `@Transactional`: calls from the same class, and private or final methods, are not advised. Full AspectJ instead changes the compiled classes and has no such limits.
- `@Transactional`, `@Cacheable`, `@Async` and `@PreAuthorize` are all built on this.
- See the code: [LogExecutionTime](../java/springboot/aop/LogExecutionTime.java), [LogExecutionTimeAspect](../java/springboot/aop/LogExecutionTimeAspect.java) and [LogExecutionTimeAspectTest](../../test/java/springboot/aop/LogExecutionTimeAspectTest.java).

### 52. How do `@Async` and `@Scheduled` work?

**Answer:**
- **`@Async`:** turn it on with `@EnableAsync`, then call a public `@Async` method of another bean. It runs on another thread, and the caller doesn't wait. It returns `void` or a `CompletableFuture`. Spring Boot gives it a thread pool (`spring.task.execution.pool.*`), or virtual threads with `spring.threads.virtual.enabled=true`.
- **`@Async` traps:** a call from the same class runs on the same thread (no proxy). An exception from a `void` method can't reach the caller: it only goes to the `AsyncUncaughtExceptionHandler`, which logs it.
- **`@Scheduled`:** turn it on with `@EnableScheduling`. `fixedRate = 5000` starts every 5 seconds; `fixedDelay = 5000` waits 5 seconds after the last run ends; `cron = "0 0 2 * * *"` runs at 2 am every day (six fields: second, minute, hour, day, month, day of week).
- **`@Scheduled` traps:** by default all jobs share one thread, so a slow job delays the others (`spring.task.scheduling.pool.size`). With two copies of the app, the job runs twice: use a lock like ShedLock, or a Kubernetes CronJob.

### 53. Mock vs stub vs spy, `ArgumentCaptor`, and Testcontainers vs H2?

**Answer:**
- **Stub:** a fake that returns fixed answers (`when(repo.findById(1L)).thenReturn(...)`). **Mock:** a fake whose calls you can also check (`verify(repo).save(any())`, `never()`). In Mockito, a `@Mock` does both. **Spy:** a real object where you replace only some methods (`spy(realObject)`, then `doReturn(x).when(spy).method()`).
- **`ArgumentCaptor`:** catches the value passed to a mock, so you can check its fields: `ArgumentCaptor<Product> captor = ArgumentCaptor.forClass(Product.class); verify(repo).save(captor.capture()); assertThat(captor.getValue().getName()).isEqualTo("Pen");`
- **H2 vs the real database:** H2 is fast and needs nothing, but it isn't PostgreSQL or MySQL: SQL details, types and locking differ, so some bugs only show up in production. **Testcontainers** starts the real database in Docker for the tests, and Spring Boot connects to it with `@ServiceConnection`. It needs Docker, so this project uses H2.
- See the mocks in [ProductServiceTest](../../test/java/springboot/service/ProductServiceTest.java).

