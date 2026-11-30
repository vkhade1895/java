package springboot.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.test.context.ActiveProfiles;
import springboot.dto.CategoryRequest;
import springboot.dto.ProductRequest;
import springboot.dto.ProductResponse;

/**
 * Shows the cache on ProductService.findById: the first read is kept in the cache, the next
 * read comes from it, and an update removes it.
 *
 * <p>Keywords: caching, @Cacheable, @CacheEvict, CacheManager, @SpringBootTest.
 *
 * <p>First written: 2026-12-01.
 */
// The same Spring setup as TransactionTrapsTest, so both tests share one started app.
@SpringBootTest
@AutoConfigureTestDatabase
@ActiveProfiles("test")
class ProductCacheTest {

    @Autowired
    private ProductService productService;

    @Autowired
    private CategoryService categoryService;

    @Autowired
    private CacheManager cacheManager;

    @Test
    void theSecondReadComesFromTheCache() {
        long id = createProduct("Cache Pen");

        ProductResponse first = productService.findById(id);
        ProductResponse second = productService.findById(id);

        // The very same object: the method didn't run again, so there was no database query
        assertThat(second).isSameAs(first);
    }

    @Test
    void anUpdateRemovesTheProductFromTheCache() {
        long id = createProduct("Cache Lamp");
        Cache cache = cacheManager.getCache("products");

        productService.findById(id);
        assertThat(cache.get(id)).isNotNull();          // kept by @Cacheable

        productService.updatePrice(id, new BigDecimal("2.00"));
        assertThat(cache.get(id)).isNull();             // removed by @CacheEvict

        assertThat(productService.findById(id).price()).isEqualByComparingTo("2.00");
    }

    private long createProduct(String name) {
        long categoryId = categoryService.create(new CategoryRequest(name + " Category")).id();
        return productService.create(new ProductRequest(name, new BigDecimal("1.50"), 1,
                categoryId, null, null, null, null)).id();
    }
}
