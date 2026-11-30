package springboot.controller;

import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;
import springboot.dto.PriceUpdateRequest;
import springboot.dto.ProductRequest;
import springboot.dto.ProductResponse;
import springboot.service.ProductService;

/**
 * The products REST API: create, read, update and delete (CRUD), each with the right HTTP
 * method and status code.
 *
 * <p>Keywords: @RestController, @RequestMapping, @GetMapping, @PostMapping, @PutMapping, PATCH
 * with @PatchMapping, DELETE with @DeleteMapping, @PathVariable, @RequestParam, @RequestBody,
 * validation with @Valid, ResponseEntity, @ResponseStatus, 201 Created, Location header,
 * 204 No Content.
 *
 * <p>First written: 2026-11-26.
 */
// The controller only handles HTTP: it reads the request, calls the service and picks the
// status code. No business logic and no repositories here.
//
//   GET    /api/products              200  all products
//   GET    /api/products?name=lap     200  products whose name contains "lap"
//   GET    /api/products/1            200, or 404 if there is no product 1
//   POST   /api/products              201  with a Location header, or 400 if the body is invalid
//   PUT    /api/products/1            200  replaces the whole product
//   PATCH  /api/products/1/price      200  changes only the price
//   DELETE /api/products/1            204  no body
@RestController
@RequestMapping("/api/products")   // the first part of the URL for every method below
public class ProductController {

    private final ProductService productService;

    public ProductController(ProductService productService) {
        this.productService = productService;
    }

    // @RequestParam reads ?name=... from the URL. required = false: it can be left out.
    // Returning an object means 200 OK, with the object turned into JSON.
    @GetMapping
    public List<ProductResponse> getAll(@RequestParam(required = false) String name) {
        return productService.findAll(name);
    }

    // @PathVariable reads {id} from the path. A missing product throws
    // ResourceNotFoundException, and GlobalExceptionHandler answers 404.
    @GetMapping("/{id}")
    public ProductResponse getById(@PathVariable Long id) {
        return productService.findById(id);
    }

    // @RequestBody turns the JSON body into a ProductRequest. @Valid checks its rules first;
    // if one is broken, the method doesn't run and the answer is 400.
    // ResponseEntity lets us choose the status (201 Created) and add the Location header with
    // the URL of the new product.
    @PostMapping
    public ResponseEntity<ProductResponse> create(@Valid @RequestBody ProductRequest request) {
        ProductResponse created = productService.create(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(created.id())
                .toUri();
        return ResponseEntity.created(location).body(created);
    }

    // PUT replaces the whole product, so the body must have every required field
    @PutMapping("/{id}")
    public ProductResponse update(@PathVariable Long id,
                                  @Valid @RequestBody ProductRequest request) {
        return productService.update(id, request);
    }

    // PATCH changes part of the product: here only the price
    @PatchMapping("/{id}/price")
    public ProductResponse updatePrice(@PathVariable Long id,
                                       @Valid @RequestBody PriceUpdateRequest request) {
        return productService.updatePrice(id, request.price());
    }

    // @ResponseStatus sets the status when the method returns normally: 204 No Content
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        productService.delete(id);
    }
}
