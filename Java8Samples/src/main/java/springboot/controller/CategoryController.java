package springboot.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import springboot.dto.CategoryRequest;
import springboot.dto.CategoryResponse;
import springboot.dto.ProductResponse;
import springboot.service.CategoryService;
import springboot.service.ProductService;

/**
 * The categories REST API: list the categories, create one, and list the products of one
 * category (a nested URL).
 *
 * <p>Keywords: @RestController, @RequestMapping, @GetMapping, @PostMapping, @PathVariable,
 * nested resource, 201 Created, 409 Conflict, OpenAPI with @Tag and @Operation.
 *
 * <p>First written: 2026-11-26.
 */
//   GET  /api/categories                 200  every category with its number of products
//   POST /api/categories                 201, or 409 if the name is already used
//   GET  /api/categories/1/products      200  the products of category 1, or 404
@Tag(name = "Categories", description = "List and create categories")
@RestController
@RequestMapping("/api/categories")
public class CategoryController {

    // Error answers come from GlobalExceptionHandler in the ProblemDetail format
    private static final String PROBLEM_JSON = "application/problem+json";

    private final CategoryService categoryService;
    private final ProductService productService;

    public CategoryController(CategoryService categoryService, ProductService productService) {
        this.categoryService = categoryService;
        this.productService = productService;
    }

    @Operation(summary = "List every category with its number of products")
    @GetMapping
    public List<CategoryResponse> getAll() {
        return categoryService.findAll();
    }

    @Operation(summary = "Create a category (ADMIN only)")
    @ApiResponse(responseCode = "201", description = "Created")
    @ApiResponse(responseCode = "400", description = "The name is blank or too long",
            content = @Content(mediaType = PROBLEM_JSON,
                    schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "409", description = "A category with this name already exists",
            content = @Content(mediaType = PROBLEM_JSON,
                    schema = @Schema(implementation = ProblemDetail.class)))
    @SecurityRequirement(name = "basicAuth")
    @PostMapping
    public ResponseEntity<CategoryResponse> create(@Valid @RequestBody CategoryRequest request) {
        // 201 with no Location header: there is no GET /api/categories/{id} to point to
        return ResponseEntity.status(HttpStatus.CREATED).body(categoryService.create(request));
    }

    // A nested URL for "the products of this category". It uses JOIN FETCH (see
    // ProductRepository.findByCategoryIdWithDetails).
    @Operation(summary = "List the products of one category")
    @ApiResponse(responseCode = "200", description = "The products, sorted by name")
    @ApiResponse(responseCode = "404", description = "No category with this id",
            content = @Content(mediaType = PROBLEM_JSON,
                    schema = @Schema(implementation = ProblemDetail.class)))
    @GetMapping("/{id}/products")
    public List<ProductResponse> getProducts(@PathVariable Long id) {
        return productService.findByCategory(id);
    }
}
