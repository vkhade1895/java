package springboot.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.data.web.PagedModel;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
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
 * 204 No Content, OpenAPI with @Tag, @Operation and @ApiResponse.
 *
 * <p>First written: 2026-11-26.
 */
// The controller only handles HTTP: it reads the request, calls the service and picks the
// status code. No business logic and no repositories here.
//
//   GET    /api/products              200  all products
//   GET    /api/products?name=lap     200  products whose name contains "lap"
//   GET    /api/products/paged?page=0&size=5&sort=price,desc   200  one page, sorted
//   GET    /api/products/1            200, or 404 if there is no product 1
//   POST   /api/products              201  with a Location header, or 400 if the body is invalid
//   PUT    /api/products/1            200  replaces the whole product
//   PATCH  /api/products/1/price      200  changes only the price
//   DELETE /api/products/1            204  no body
//
// @Tag, @Operation and @ApiResponse only describe the endpoints in the Swagger spec. They don't
// change what the code does.
@Tag(name = "Products", description = "Create, read, update and delete products")
@RestController
@RequestMapping("/api/products")   // the first part of the URL for every method below
public class ProductController {

    // Error answers come from GlobalExceptionHandler in the ProblemDetail format
    private static final String PROBLEM_JSON = "application/problem+json";

    private final ProductService productService;

    public ProductController(ProductService productService) {
        this.productService = productService;
    }

    // @RequestParam reads ?name=... from the URL. required = false: it can be left out.
    // Returning an object means 200 OK, with the object turned into JSON.
    @Operation(summary = "List all products, or search them by name")
    @GetMapping
    public List<ProductResponse> getAll(
            @Parameter(description = "Part of the name, in any case, like 'lap'")
            @RequestParam(required = false) String name) {
        return productService.findAll(name);
    }

    // Paging: Spring fills the Pageable from ?page= (starts at 0), &size= and &sort=field,asc|desc.
    // @PageableDefault is used when they are missing. The largest page size is set in
    // application.yml. PagedModel is the stable JSON shape for a page: {"content": [...],
    // "page": {"size", "number", "totalElements", "totalPages"}}.
    // @ParameterObject shows page, size and sort as separate parameters in Swagger.
    @Operation(summary = "List products one page at a time, sorted")
    @GetMapping("/paged")
    public PagedModel<ProductResponse> getPage(
            @ParameterObject @PageableDefault(size = 5, sort = "name") Pageable pageable) {
        return new PagedModel<>(productService.findPage(pageable));
    }

    // @PathVariable reads {id} from the path. A missing product throws
    // ResourceNotFoundException, and GlobalExceptionHandler answers 404.
    @Operation(summary = "Get one product")
    @ApiResponse(responseCode = "200", description = "The product")
    @ApiResponse(responseCode = "404", description = "No product with this id",
            content = @Content(mediaType = PROBLEM_JSON,
                    schema = @Schema(implementation = ProblemDetail.class)))
    @GetMapping("/{id}")
    public ProductResponse getById(@PathVariable Long id) {
        return productService.findById(id);
    }

    // @RequestBody turns the JSON body into a ProductRequest. @Valid checks its rules first;
    // if one is broken, the method doesn't run and the answer is 400.
    // ResponseEntity lets us choose the status (201 Created) and add the Location header with
    // the URL of the new product.
    @Operation(summary = "Create a product")
    @ApiResponse(responseCode = "201", description = "Created. The Location header has its URL")
    @ApiResponse(responseCode = "400", description = "The body breaks a rule, or isn't JSON",
            content = @Content(mediaType = PROBLEM_JSON,
                    schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "404", description = "No category with this categoryId",
            content = @Content(mediaType = PROBLEM_JSON,
                    schema = @Schema(implementation = ProblemDetail.class)))
    @SecurityRequirement(name = "basicAuth")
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
    @Operation(summary = "Replace a whole product")
    @ApiResponse(responseCode = "200", description = "The updated product")
    @ApiResponse(responseCode = "400", description = "The body breaks a rule, or isn't JSON",
            content = @Content(mediaType = PROBLEM_JSON,
                    schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "404", description = "No product or no category with this id",
            content = @Content(mediaType = PROBLEM_JSON,
                    schema = @Schema(implementation = ProblemDetail.class)))
    @SecurityRequirement(name = "basicAuth")
    @PutMapping("/{id}")
    public ProductResponse update(@PathVariable Long id,
                                  @Valid @RequestBody ProductRequest request) {
        return productService.update(id, request);
    }

    // PATCH changes part of the product: here only the price
    @Operation(summary = "Change only the price of a product")
    @ApiResponse(responseCode = "200", description = "The updated product")
    @ApiResponse(responseCode = "400", description = "The price is missing, 0 or less",
            content = @Content(mediaType = PROBLEM_JSON,
                    schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "404", description = "No product with this id",
            content = @Content(mediaType = PROBLEM_JSON,
                    schema = @Schema(implementation = ProblemDetail.class)))
    @SecurityRequirement(name = "basicAuth")
    @PatchMapping("/{id}/price")
    public ProductResponse updatePrice(@PathVariable Long id,
                                       @Valid @RequestBody PriceUpdateRequest request) {
        return productService.updatePrice(id, request.price());
    }

    // @ResponseStatus sets the status when the method returns normally: 204 No Content
    @Operation(summary = "Delete a product (ADMIN only)")
    @ApiResponse(responseCode = "204", description = "Deleted")
    @ApiResponse(responseCode = "404", description = "No product with this id",
            content = @Content(mediaType = PROBLEM_JSON,
                    schema = @Schema(implementation = ProblemDetail.class)))
    @SecurityRequirement(name = "basicAuth")
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        productService.delete(id);
    }
}
