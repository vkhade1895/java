package springboot.repository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import springboot.dto.CategoryResponse;
import springboot.entity.Category;
import springboot.entity.Product;
import springboot.entity.ProductDetails;
import springboot.entity.Tag;

/**
 * Checks the three relationships against a real (in-memory) database: what is saved, what
 * cascade deletes, and the custom queries.
 *
 * <p>Keywords: @DataJpaTest, TestEntityManager, flush and clear, one-to-many, many-to-one,
 * one-to-one, many-to-many, cascade, orphanRemoval, JPQL.
 *
 * <p>First written: 2026-11-26.
 */
// @DataJpaTest: a "slice" test that starts only JPA: entities, repositories and an in-memory
// H2 database in place of the file in application.yml. Each test runs in a transaction that
// is rolled back at the end, so tests don't see each other's rows.
@DataJpaTest
class ProductRepositoryTest {

    @Autowired
    private TestEntityManager entityManager;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private CategoryRepository categoryRepository;

    @Test
    void savesAndLoadsAllThreeRelationships() {
        Category books = entityManager.persist(new Category("Books"));
        Tag java = entityManager.persist(new Tag("java"));
        Product product = new Product("Java Basics", new BigDecimal("35.00"), 12);
        product.setDetails(new ProductDetails("A beginner's book", "Study Press"));
        books.addProduct(product);
        product.addTag(java);
        productRepository.save(product);

        // flush(): run the INSERTs now. clear(): forget every loaded object, so the reads
        // below really come from the database and not from memory.
        entityManager.flush();
        entityManager.clear();

        Product loaded = productRepository
                .findByNameContainingIgnoreCaseOrderByNameAsc("basics").getFirst();
        assertThat(loaded.getCategory().getName()).isEqualTo("Books");               // many-to-one
        assertThat(loaded.getDetails().getManufacturer()).isEqualTo("Study Press");  // one-to-one
        // many-to-many
        assertThat(loaded.getTags()).extracting(Tag::getName).containsExactly("java");
        assertThat(loaded.getVersion()).isZero();      // @Version starts at 0
        assertThat(loaded.getCreatedAt()).isNotNull(); // set by @PrePersist

        // The inverse sides (mappedBy) show the same rows from the other end
        assertThat(entityManager.find(Category.class, books.getId()).getProducts()).hasSize(1);
        assertThat(entityManager.find(Tag.class, java.getId()).getProducts()).hasSize(1);
    }

    @Test
    void deletingAProductDeletesItsDetailsButKeepsTheCategoryAndTags() {
        Category books = entityManager.persist(new Category("Books"));
        Tag sale = entityManager.persist(new Tag("sale"));
        Product product = new Product("Old Atlas", new BigDecimal("15.50"), 0);
        product.setDetails(new ProductDetails("The 2010 edition", "Map House"));
        books.addProduct(product);
        product.addTag(sale);
        productRepository.save(product);
        entityManager.flush();
        Long detailsId = product.getDetails().getId();

        productRepository.delete(product);
        entityManager.flush();
        entityManager.clear();

        assertThat(entityManager.find(ProductDetails.class, detailsId)).isNull(); // cascade
        assertThat(entityManager.find(Category.class, books.getId())).isNotNull();
        assertThat(entityManager.find(Tag.class, sale.getId())).isNotNull();       // shared
    }

    @Test
    void replacingTheDetailsDeletesTheOldRow() {
        Category books = entityManager.persist(new Category("Books"));
        Product product = new Product("Java Basics", new BigDecimal("35.00"), 12);
        product.setDetails(new ProductDetails("First text", "Study Press"));
        books.addProduct(product);
        productRepository.save(product);
        entityManager.flush();
        Long oldDetailsId = product.getDetails().getId();

        product.setDetails(new ProductDetails("New text", "Study Press"));
        entityManager.flush();

        assertThat(entityManager.find(ProductDetails.class, oldDetailsId)).isNull(); // orphan
    }

    @Test
    void countsProductsPerCategoryAndKeepsEmptyCategories() {
        Category books = entityManager.persist(new Category("Books"));
        entityManager.persist(new Category("Garden"));
        Product product = new Product("Java Basics", new BigDecimal("35.00"), 12);
        books.addProduct(product);
        productRepository.save(product);
        entityManager.flush();

        List<CategoryResponse> categories = categoryRepository.findAllWithProductCount();

        assertThat(categories).extracting(CategoryResponse::name, CategoryResponse::productCount)
                .containsExactly(tuple("Books", 1L), tuple("Garden", 0L));   // LEFT JOIN
    }
}
