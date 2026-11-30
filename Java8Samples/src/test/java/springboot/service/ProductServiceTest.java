package springboot.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import springboot.dto.ProductRequest;
import springboot.dto.ProductResponse;
import springboot.entity.Category;
import springboot.entity.Product;
import springboot.entity.ProductStatus;
import springboot.entity.Tag;
import springboot.exception.ResourceNotFoundException;
import springboot.repository.CategoryRepository;
import springboot.repository.ProductRepository;
import springboot.repository.TagRepository;

/**
 * A plain unit test of ProductService with Mockito: no Spring, no database, so it runs in
 * milliseconds. The repositories are mocks (fake objects that return what we tell them to).
 *
 * <p>Keywords: unit test, JUnit 6, Mockito, @ExtendWith, @Mock, @InjectMocks, when/thenReturn,
 * verify, AssertJ, assertThatThrownBy.
 *
 * <p>First written: 2026-11-26.
 */
// @ExtendWith(MockitoExtension.class): Mockito creates the @Mock fields before each test.
// @InjectMocks: creates a real ProductService and passes the mocks to its constructor.
@ExtendWith(MockitoExtension.class)
class ProductServiceTest {

    @Mock
    private ProductRepository productRepository;

    @Mock
    private CategoryRepository categoryRepository;

    @Mock
    private TagRepository tagRepository;

    @InjectMocks
    private ProductService productService;

    @Test
    void findByIdThrowsNotFoundForAMissingProduct() {
        // Arrange: tell the mock what to return
        when(productRepository.findById(99L)).thenReturn(Optional.empty());

        // Act and assert
        assertThatThrownBy(() -> productService.findById(99L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Product 99 was not found");
    }

    @Test
    void createSetsTheCategoryDetailsAndTags() {
        when(categoryRepository.findById(1L)).thenReturn(Optional.of(new Category("Books")));
        when(tagRepository.findByName("java")).thenReturn(Optional.empty());
        // thenAnswer: return the same object that was passed in, like a real save() does
        when(tagRepository.save(any(Tag.class))).thenAnswer(call -> call.getArgument(0));
        when(productRepository.save(any(Product.class))).thenAnswer(call -> call.getArgument(0));

        ProductRequest request = new ProductRequest("Java Basics", new BigDecimal("35.00"), 12,
                1L, null, "A beginner's book", "Study Press", Set.of(" Java "));
        ProductResponse response = productService.create(request);

        assertThat(response.category()).isEqualTo("Books");
        assertThat(response.manufacturer()).isEqualTo("Study Press");
        assertThat(response.tags()).containsExactly("java");    // trimmed and lower case
        assertThat(response.status()).isEqualTo(ProductStatus.ACTIVE);
        verify(productRepository).save(any(Product.class));     // save() was called once
    }

    @Test
    void createWithAnUnknownCategorySavesNothing() {
        when(categoryRepository.findById(5L)).thenReturn(Optional.empty());

        ProductRequest request = new ProductRequest("Pen", new BigDecimal("1.50"), 3, 5L,
                null, null, null, null);

        assertThatThrownBy(() -> productService.create(request))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Category 5 was not found");
        verify(productRepository, never()).save(any());
    }
}
