Feature: Security
  As the owner of the shop API
  I want only logged-in users to change data, and only admins to do the risky things
  So that nobody can break the shop by accident or on purpose

  # The two demo users: admin / admin123 (role ADMIN) and user / user123 (role USER).
  # 401 = not logged in (or a wrong password). 403 = logged in, but not allowed.

  Background:
    Given these categories exist:
      | name  |
      | Books |
    And these products exist:
      | name        | price | stock | category | tags | description |
      | Java Basics | 35.00 | 12    | Books    |      |             |

  Scenario: Anyone can read products and categories
    Given I am not logged in
    When I send GET "/api/products"
    Then the response status is 200
    When I send GET "/api/categories"
    Then the response status is 200

  Scenario: Changing data without logging in gives 401
    Given I am not logged in
    When I send POST "/api/products" with body:
      """
      {"name": "Pen", "price": 1.50, "stock": 1, "categoryId": {Books}}
      """
    Then the response status is 401
    And the response content type is "application/problem+json"
    And the response header "WWW-Authenticate" is "Basic realm=\"java-samples\""

  Scenario: A wrong password gives 401
    Given I log in as "admin" with the password "wrong"
    When I send POST "/api/categories" with body:
      """
      {"name": "Toys"}
      """
    Then the response status is 401

  Scenario: A user can create a product
    Given I am logged in as "user"
    When I send POST "/api/products" with body:
      """
      {"name": "Pen", "price": 1.50, "stock": 1, "categoryId": {Books}}
      """
    Then the response status is 201

  Scenario: A user can't create a category (a URL rule)
    Given I am logged in as "user"
    When I send POST "/api/categories" with body:
      """
      {"name": "Toys"}
      """
    Then the response status is 403
    And the response content type is "application/problem+json"
    And the response field "detail" is "You are logged in, but you are not allowed to do this."

  Scenario: A user can't delete a product (a method rule, @PreAuthorize)
    Given I am logged in as "user"
    When I send DELETE "/api/products/{Java Basics}"
    Then the response status is 403
    When I send GET "/api/products/{Java Basics}"
    Then the response status is 200

  Scenario: An admin can create a category and delete a product
    Given I am logged in as "admin"
    When I send POST "/api/categories" with body:
      """
      {"name": "Toys"}
      """
    Then the response status is 201
    When I send DELETE "/api/products/{Java Basics}"
    Then the response status is 204
