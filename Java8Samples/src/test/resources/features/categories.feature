Feature: Categories API
  As a user of the shop API
  I want to list and create categories, and see the products in each one
  So that products are easy to find

  # No Background here: each scenario creates only the data it needs.

  Scenario: With no data, both lists are empty
    When I send GET "/api/categories"
    Then the response status is 200
    And the response has 0 items
    When I send GET "/api/products"
    Then the response has 0 items

  Scenario: List the categories with their number of products, sorted by name
    Given these categories exist:
      | name        |
      | Electronics |
      | Books       |
    And these products exist:
      | name       | price  | stock | category    | tags | description |
      | Laptop     | 999.99 | 5     | Electronics |      |             |
      | Headphones | 59.90  | 25    | Electronics |      |             |
    When I send GET "/api/categories"
    Then the response status is 200
    And the response field "[*].name" is "Books, Electronics"
    And the response field "[*].productCount" is "0, 2"

  Scenario: Create a category
    When I send POST "/api/categories" with body:
      """
      {"name": "  Toys  "}
      """
    Then the response status is 201
    And the response field "id" exists
    And the response field "name" is "Toys"
    And the response field "productCount" is "0"

  Scenario: A name that is already used, in any case, gives 409
    Given these categories exist:
      | name  |
      | Books |
    When I send POST "/api/categories" with body:
      """
      {"name": "BOOKS"}
      """
    Then the response status is 409
    And the response content type is "application/problem+json"
    And the response field "detail" is "Category 'BOOKS' already exists"

  Scenario Outline: A name that breaks a rule gives 400 (<case>)
    When I send POST "/api/categories" with body:
      """
      {"name": "<name>"}
      """
    Then the response status is 400
    And the response field "errors.name" is "<message>"

    Examples:
      | case                | name                                                | message                       |
      | blank name          |                                                     | must not be blank             |
      | 51 characters       | aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa | size must be between 0 and 50 |

  Scenario: List the products of one category, sorted by name
    Given these categories exist:
      | name        |
      | Electronics |
      | Books       |
    And these products exist:
      | name        | price  | stock | category    | tags | description |
      | Laptop      | 999.99 | 5     | Electronics | sale |             |
      | Java Basics | 35.00  | 12    | Books       |      |             |
      | Clean Code  | 39.50  | 4     | Books       |      |             |
    When I send GET "/api/categories/{Books}/products"
    Then the response status is 200
    And the response has 2 items
    And the response field "[*].name" is "Clean Code, Java Basics"
    And the response field "[*].category" is "Books, Books"

  Scenario: A category with no products gives an empty list
    Given these categories exist:
      | name   |
      | Garden |
    When I send GET "/api/categories/{Garden}/products"
    Then the response status is 200
    And the response has 0 items

  Scenario: The products of a category that doesn't exist gives 404
    When I send GET "/api/categories/999/products"
    Then the response status is 404
    And the response field "detail" is "Category 999 was not found"

  Scenario: DELETE on the categories list gives 405
    When I send DELETE "/api/categories"
    Then the response status is 405
