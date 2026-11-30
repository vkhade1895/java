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
