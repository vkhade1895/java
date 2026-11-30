Feature: The app is running and documented
  As a developer
  I want a hello endpoint and a Swagger spec
  So that I can check the app and see every endpoint

  Scenario: Say hello
    When I send GET "/hello"
    Then the response status is 200
    And the response body is "Hello from Spring Boot! (app: java-samples, help: support@example.com)"

  Scenario Outline: The Swagger spec lists <method> <path>
    When I send GET "/v3/api-docs"
    Then the response status is 200
    And the response field "info.title" is "Java Samples API"
    And the response field "paths['<path>'].<method>" exists

    Examples:
      | method | path                          |
      | get    | /hello                        |
      | get    | /api/products                 |
      | post   | /api/products                 |
      | get    | /api/products/paged           |
      | get    | /api/products/{id}            |
      | put    | /api/products/{id}            |
      | delete | /api/products/{id}            |
      | patch  | /api/products/{id}/price      |
      | get    | /api/categories               |
      | post   | /api/categories               |
      | get    | /api/categories/{id}/products |

  Scenario: The Swagger UI page opens
    When I send GET "/swagger-ui/index.html"
    Then the response status is 200

  # RequestIdFilter runs for every request. ControllerLoggingInterceptor runs only for /api
  # requests that get past the security filters, and names the controller method.

  Scenario: Every answer has a request id (the filter)
    When I send GET "/hello"
    Then the response header "X-Request-Id" exists

  Scenario: A request id sent by the client comes back (the filter)
    When I send GET "/api/products" with the header "X-Request-Id" set to "order-123"
    Then the response header "X-Request-Id" is "order-123"

  Scenario: The interceptor names the controller method
    When I send GET "/api/products"
    Then the response header "X-Handled-By" is "ProductController.getAll"

  Scenario: The interceptor skips URLs outside /api
    When I send GET "/hello"
    Then the response header "X-Handled-By" is missing

  Scenario: A request that the security filters reject never reaches the interceptor
    Given I am not logged in
    When I send POST "/api/categories" with body:
      """
      {"name": "Toys"}
      """
    Then the response status is 401
    And the response header "X-Request-Id" exists
    And the response header "X-Handled-By" is missing
