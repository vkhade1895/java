Feature: Products API
  As a user of the shop API
  I want to create, read, update and delete products
  So that the shop always shows the right products

  # Background runs before every scenario in this file.
  # {Laptop} or {Books} in a path or body means "the id of Laptop" or "the id of Books".
  # The products are saved in neither name nor price order, so the sort scenarios really test
  # the sort.
  Background:
    Given these categories exist:
      | name        |
      | Electronics |
      | Books       |
      | Garden      |
    And these products exist:
      | name       | price  | stock | category    | tags       | description    |
      | Old Atlas  | 15.50  | 0     | Books       | sale       |                |
      | Laptop     | 999.99 | 5     | Electronics | sale, new  | 14-inch screen |
      | Headphones | 59.90  | 25    | Electronics | bestseller |                |

  # ---------- GET /api/products ----------

  Scenario: List all products, sorted by name
    When I send GET "/api/products"
    Then the response status is 200
    And the response has 3 items
    And the response field "[*].name" is "Headphones, Laptop, Old Atlas"

  Scenario: Search products by name, in any case
    When I send GET "/api/products?name=LAP"
    Then the response status is 200
    And the response has 1 items
    And the response field "[0].name" is "Laptop"

  Scenario: A search with no match gives an empty list
    When I send GET "/api/products?name=tablet"
    Then the response status is 200
    And the response has 0 items

  # ---------- GET /api/products/paged ----------

  Scenario: List products one page at a time, most expensive first
    When I send GET "/api/products/paged?page=0&size=2&sort=price,desc"
    Then the response status is 200
    And the response field "content[*].name" is "Laptop, Headphones"
    And the response field "page.totalElements" is "3"
    And the response field "page.totalPages" is "2"

  Scenario: A sort field that doesn't exist gives 400
    When I send GET "/api/products/paged?sort=nope"
    Then the response status is 400
    And the response field "detail" is "Unknown sort field: nope"

  # ---------- GET /api/products/{id} ----------

  Scenario: Get one product, with its category, details and tags
    When I send GET "/api/products/{Laptop}"
    Then the response status is 200
    And the response field "name" is "Laptop"
    And the response field "price" is "999.99"
    And the response field "status" is "ACTIVE"
    And the response field "category" is "Electronics"
    And the response field "description" is "14-inch screen"
    And the response field "tags" is "new, sale"
    And the response field "version" is "0"
    And the response field "createdAt" exists

  Scenario: Getting a product that doesn't exist gives 404
    When I send GET "/api/products/999"
    Then the response status is 404
    And the response content type is "application/problem+json"
    And the response field "detail" is "Product 999 was not found"

  Scenario: An id that isn't a number gives 400
    When I send GET "/api/products/abc"
    Then the response status is 400

  # ---------- POST /api/products ----------

  Scenario: Create a product
    When I send POST "/api/products" with body:
      """
      {"name": "Desk Lamp", "price": 24.99, "stock": 7, "categoryId": {Garden},
       "description": "LED lamp", "manufacturer": "Acme", "tags": [" Home ", "NEW"]}
      """
    Then the response status is 201
    And the response has a Location header for the new product
    And the response field "name" is "Desk Lamp"
    And the response field "category" is "Garden"
    And the response field "status" is "ACTIVE"
    And the response field "manufacturer" is "Acme"
    And the response field "tags" is "home, new"

  Scenario: Create a product with a status
    When I send POST "/api/products" with body:
      """
      {"name": "Globe", "price": 30.00, "stock": 0, "categoryId": {Books}, "status": "DISCONTINUED"}
      """
    Then the response status is 201
    And the response field "status" is "DISCONTINUED"

  Scenario: A new product can use a tag that already exists
    When I send POST "/api/products" with body:
      """
      {"name": "Speaker", "price": 49.00, "stock": 3, "categoryId": {Electronics}, "tags": ["bestseller"]}
      """
    Then the response status is 201
    And the response field "tags" is "bestseller"

  Scenario Outline: Creating a product that breaks a rule gives 400 (<case>)
    When I send POST "/api/products" with body:
      """
      <body>
      """
    Then the response status is 400
    And the response content type is "application/problem+json"
    And the response field "errors.<field>" is "<message>"

    Examples:
      | case               | body                                                                       | field       | message                                              |
      | blank name         | {"name": " ", "price": 1.50, "stock": 1, "categoryId": {Books}}            | name        | must not be blank                                    |
      | no price           | {"name": "Pen", "stock": 1, "categoryId": {Books}}                         | price       | must not be null                                     |
      | negative price     | {"name": "Pen", "price": -1, "stock": 1, "categoryId": {Books}}            | price       | must be greater than 0                               |
      | 3 decimals         | {"name": "Pen", "price": 1.999, "stock": 1, "categoryId": {Books}}         | price       | numeric value out of bounds (<8 digits>.<2 digits> expected) |
      | negative stock     | {"name": "Pen", "price": 1.50, "stock": -1, "categoryId": {Books}}         | stock       | must be greater than or equal to 0                   |
      | no category        | {"name": "Pen", "price": 1.50, "stock": 1}                                 | categoryId  | must not be null                                     |
      | blank tag          | {"name": "Pen", "price": 1.50, "stock": 1, "categoryId": {Books}, "tags": [""]} | ['tags[]'] | must not be blank                               |

  Scenario: A status that doesn't exist gives 400
    When I send POST "/api/products" with body:
      """
      {"name": "Pen", "price": 1.50, "stock": 1, "categoryId": {Books}, "status": "SOLD_OUT"}
      """
    Then the response status is 400

  Scenario: Broken JSON gives 400
    When I send POST "/api/products" with body:
      """
      {"name":
      """
    Then the response status is 400
    And the response field "detail" is "Failed to read request"

  Scenario: A body that isn't JSON gives 415
    When I send POST "/api/products" as "text/plain" with body:
      """
      Laptop
      """
    Then the response status is 415

  Scenario: A category that doesn't exist gives 404
    When I send POST "/api/products" with body:
      """
      {"name": "Pen", "price": 1.50, "stock": 1, "categoryId": 999}
      """
    Then the response status is 404
    And the response field "detail" is "Category 999 was not found"

  # ---------- PUT /api/products/{id} ----------

  Scenario: Replace a product and move it to another category
    When I send PUT "/api/products/{Laptop}" with body:
      """
      {"name": "Garden Laptop", "price": 899.00, "stock": 2, "categoryId": {Garden},
       "description": "Solar", "tags": ["outdoor"]}
      """
    Then the response status is 200
    And the response field "name" is "Garden Laptop"
    And the response field "category" is "Garden"
    And the response field "description" is "Solar"
    And the response field "tags" is "outdoor"
    And the response field "version" is "1"
    When I send GET "/api/categories"
    Then the response field "[?(@.name == 'Garden')].productCount" is "1"
    And the response field "[?(@.name == 'Electronics')].productCount" is "1"

  Scenario: Replacing a product that doesn't exist gives 404
    When I send PUT "/api/products/999" with body:
      """
      {"name": "Pen", "price": 1.50, "stock": 1, "categoryId": {Books}}
      """
    Then the response status is 404
    And the response field "detail" is "Product 999 was not found"

  Scenario: Moving a product to a category that doesn't exist gives 404
    When I send PUT "/api/products/{Laptop}" with body:
      """
      {"name": "Laptop", "price": 999.99, "stock": 5, "categoryId": 999}
      """
    Then the response status is 404
    And the response field "detail" is "Category 999 was not found"

  Scenario: Replacing a product with a broken body gives 400
    When I send PUT "/api/products/{Laptop}" with body:
      """
      {"name": ""}
      """
    Then the response status is 400
    And the response field "errors.name" is "must not be blank"

  # ---------- PATCH /api/products/{id}/price ----------

  Scenario: Change only the price
    When I send PATCH "/api/products/{Laptop}/price" with body:
      """
      {"price": 899.00}
      """
    Then the response status is 200
    And the response field "price" is "899.00"
    And the response field "name" is "Laptop"
    And the response field "tags" is "new, sale"
    And the response field "version" is "1"

  Scenario: A price of 0 gives 400
    When I send PATCH "/api/products/{Laptop}/price" with body:
      """
      {"price": 0}
      """
    Then the response status is 400
    And the response field "errors.price" is "must be greater than 0"

  Scenario: Changing the price of a product that doesn't exist gives 404
    When I send PATCH "/api/products/999/price" with body:
      """
      {"price": 10}
      """
    Then the response status is 404

  # ---------- DELETE /api/products/{id} ----------

  Scenario: Delete a product
    When I send DELETE "/api/products/{Laptop}"
    Then the response status is 204
    And the response body is empty
    When I send GET "/api/products/{Laptop}"
    Then the response status is 404
    When I send GET "/api/categories"
    Then the response field "[?(@.name == 'Electronics')].productCount" is "1"

  Scenario: Deleting a product that doesn't exist gives 404
    When I send DELETE "/api/products/999"
    Then the response status is 404

  # ---------- Wrong HTTP method ----------

  Scenario: DELETE on the products list gives 405
    When I send DELETE "/api/products"
    Then the response status is 405
    And the response content type is "application/problem+json"
