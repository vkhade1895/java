package springboot.config;

import java.math.BigDecimal;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import springboot.dto.CategoryRequest;
import springboot.dto.ProductRequest;
import springboot.entity.ProductStatus;
import springboot.service.CategoryService;
import springboot.service.ProductService;

/**
 * Adds a few categories, products and tags when the app starts in the dev profile, so the API
 * has data to show. It adds them only once, because the database is a file.
 *
 * <p>Keywords: @Configuration, @Bean, @Profile, CommandLineRunner, sample data.
 *
 * <p>First written: 2026-11-26.
 */
// @Configuration: a class that defines beans with @Bean methods.
// @Component vs @Bean: @Component goes on your own class and Spring finds it by scanning.
// @Bean goes on a method that creates the object yourself, which also works for classes you
// can't annotate, like CommandLineRunner here or a class from a library.
@Configuration
public class SampleDataConfig {

    private static final Logger log = LoggerFactory.getLogger(SampleDataConfig.class);

    // @Profile("dev"): this bean exists only when the dev profile is active, so the tests and
    // production never get sample data. Spring Boot runs every CommandLineRunner bean once,
    // right after the app has started.
    @Bean
    @Profile("dev")
    CommandLineRunner loadSampleData(CategoryService categoryService,
                                     ProductService productService) {
        return args -> {
            if (!categoryService.findAll().isEmpty()) {
                log.info("Sample data is already in the database");
                return;
            }
            Long electronics = categoryService.create(new CategoryRequest("Electronics")).id();
            Long books = categoryService.create(new CategoryRequest("Books")).id();
            categoryService.create(new CategoryRequest("Garden"));   // no products: count 0

            productService.create(new ProductRequest("Laptop", new BigDecimal("999.99"), 5,
                    electronics, null, "14-inch screen, 16 GB memory", "Acme",
                    Set.of("new", "sale")));
            productService.create(new ProductRequest("Headphones", new BigDecimal("59.90"), 25,
                    electronics, null, "Wireless, with noise cancelling", "Acme",
                    Set.of("bestseller")));
            productService.create(new ProductRequest("Java Basics", new BigDecimal("35.00"), 12,
                    books, null, "A beginner's book", "Study Press", Set.of("bestseller")));
            productService.create(new ProductRequest("Old Atlas", new BigDecimal("15.50"), 0,
                    books, ProductStatus.DISCONTINUED, "The 2010 edition", "Map House",
                    Set.of("sale")));
            log.info("Added sample data: 3 categories, 4 products and 3 tags");
        };
    }
}
