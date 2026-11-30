package springboot.controller;

import static org.hamcrest.Matchers.endsWith;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithAnonymousUser;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import springboot.config.SecurityConfig;
import springboot.dto.ProductRequest;
import springboot.dto.ProductResponse;
import springboot.entity.ProductStatus;
import springboot.exception.ResourceNotFoundException;
import springboot.service.ProductService;

/**
 * A web-layer test of ProductController: it checks the URLs, JSON, status codes and error
 * answers, with a mock service and no server or database.
 *
 * <p>Keywords: @WebMvcTest, MockMvc, @MockitoBean, jsonPath, status codes, slice test, login
 * with @WithMockUser and @WithAnonymousUser, @Import.
 *
 * <p>First written: 2026-11-26.
 */
// @WebMvcTest(ProductController.class): a "slice" test that starts only the web layer: this
// controller, GlobalExceptionHandler, JSON and validation. No services, repositories or
// database. MockMvc sends fake HTTP requests without starting Tomcat.
// @MockitoBean puts a Mockito mock into Spring in place of the real ProductService.
// (It replaces @MockBean, which Spring Boot 4 removed.)
// @Import(SecurityConfig.class): a slice test doesn't load our @Configuration classes, so
// without it Spring Boot's default security would lock every URL.
// @WithMockUser: every test runs as a logged-in ADMIN, with no password needed.
@WebMvcTest(ProductController.class)
@Import(SecurityConfig.class)
@WithMockUser(roles = "ADMIN")
class ProductControllerTest {

    @Autowired   // in tests, field injection is fine: JUnit creates the test class, not you
    private MockMvc mockMvc;

    @MockitoBean
    private ProductService productService;

    private static final ProductResponse LAPTOP = new ProductResponse(1L, "Laptop",
            new BigDecimal("999.99"), 5, ProductStatus.ACTIVE, "Electronics", "14-inch",
            "Acme", List.of("new"), 0L, Instant.parse("2026-11-26T10:00:00Z"),
            Instant.parse("2026-11-26T10:00:00Z"));

    @Test
    void getByIdReturns200AndTheProductAsJson() throws Exception {
        when(productService.findById(1L)).thenReturn(LAPTOP);

        mockMvc.perform(get("/api/products/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Laptop"))
                .andExpect(jsonPath("$.category").value("Electronics"))
                .andExpect(jsonPath("$.tags[0]").value("new"));
    }

    @Test
    void getByIdReturns404ForAMissingProduct() throws Exception {
        when(productService.findById(99L)).thenThrow(new ResourceNotFoundException("Product", 99L));

        mockMvc.perform(get("/api/products/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Product 99 was not found"));
    }

    @Test
    void createReturns201WithALocationHeader() throws Exception {
        when(productService.create(any(ProductRequest.class))).thenReturn(LAPTOP);

        mockMvc.perform(post("/api/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name": "Laptop", "price": 999.99, "stock": 5, "categoryId": 1,
                                 "tags": ["new"]}"""))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", endsWith("/api/products/1")))
                .andExpect(jsonPath("$.id").value(1));
    }

    @Test
    void createReturns400WithFieldErrorsForAnInvalidBody() throws Exception {
        // A blank name, a negative price, and no stock or categoryId
        mockMvc.perform(post("/api/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name": " ", "price": -5}"""))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.name").value("must not be blank"))
                .andExpect(jsonPath("$.errors.price").value("must be greater than 0"))
                .andExpect(jsonPath("$.errors.stock").exists())
                .andExpect(jsonPath("$.errors.categoryId").exists());
    }

    @Test
    @WithAnonymousUser   // this one test runs with no login
    void createWithoutLoginReturns401() throws Exception {
        mockMvc.perform(post("/api/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void deleteReturns204() throws Exception {
        mockMvc.perform(delete("/api/products/1"))
                .andExpect(status().isNoContent());

        verify(productService).delete(1L);
    }
}
