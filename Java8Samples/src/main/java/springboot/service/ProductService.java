package springboot.service;

import java.math.BigDecimal;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import springboot.aop.LogExecutionTime;
import springboot.dto.ProductRequest;
import springboot.dto.ProductResponse;
import springboot.entity.Category;
import springboot.entity.Product;
import springboot.entity.ProductDetails;
import springboot.entity.ProductStatus;
import springboot.entity.Tag;
import springboot.exception.ResourceNotFoundException;
import springboot.repository.CategoryRepository;
import springboot.repository.ProductRepository;
import springboot.repository.TagRepository;

/**
 * The business logic for products: read, create, update and delete them in transactions, and
 * turn entities into DTOs. The controller calls it; it calls the repositories.
 *
 * <p>Keywords: @Service, @Transactional, readOnly, constructor injection, dirty checking,
 * flush, cascade, entity to DTO, SLF4J logging, method security with @PreAuthorize, paging,
 * caching with @Cacheable and @CacheEvict, AOP with a custom annotation.
 *
 * <p>First written: 2026-11-26.
 */
// @Service: a Spring bean (like @Component) that holds business logic. Spring creates one
// object (a singleton) and passes it to the classes that need it.
//
// @Transactional(readOnly = true) on the class: every method runs in a read-only transaction,
// unless the method has its own @Transactional, like the write methods below. Read-only lets
// Hibernate skip the change checks, so reads are a little faster.
@Service
@Transactional(readOnly = true)
public class ProductService {

    private static final Logger log = LoggerFactory.getLogger(ProductService.class);

    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;
    private final TagRepository tagRepository;

    // Constructor injection: the dependencies are final and can't be forgotten, and a unit test
    // can pass in mocks (see ProductServiceTest). Better than @Autowired on a field.
    public ProductService(ProductRepository productRepository,
                          CategoryRepository categoryRepository, TagRepository tagRepository) {
        this.productRepository = productRepository;
        this.categoryRepository = categoryRepository;
        this.tagRepository = tagRepository;
    }

    // All products, or the ones whose name contains the given text.
    // Both queries load the category, details and tags in one query (@EntityGraph).
    // @LogExecutionTime: LogExecutionTimeAspect logs how long this method takes.
    @LogExecutionTime
    public List<ProductResponse> findAll(String nameContains) {
        List<Product> products = (nameContains == null || nameContains.isBlank())
                ? productRepository.findAllByOrderByNameAsc()
                : productRepository.findByNameContainingIgnoreCaseOrderByNameAsc(
                        nameContains.strip());
        return products.stream().map(ProductResponse::from).toList();
    }

    // One page of products, sorted. Page.map turns each entity into a DTO and keeps the page
    // numbers (number, size, totalElements, totalPages).
    @LogExecutionTime
    public Page<ProductResponse> findPage(Pageable pageable) {
        return productRepository.findAll(pageable).map(ProductResponse::from);
    }

    // @Cacheable: the first call runs the method and keeps the answer in the "products" cache,
    // under the key id. The next calls with the same id return the kept answer, with no
    // database query. The cache holds the DTO (a record that can't change), never the entity.
    @Cacheable(cacheNames = "products", key = "#id")
    public ProductResponse findById(Long id) {
        // One product: its lazy fields are loaded with a few small queries when the DTO
        // reads them. That's fine for one row; the N+1 problem is about lists.
        return ProductResponse.from(getProduct(id));
    }

    @LogExecutionTime
    public List<ProductResponse> findByCategory(Long categoryId) {
        if (!categoryRepository.existsById(categoryId)) {
            throw new ResourceNotFoundException("Category", categoryId);
        }
        return productRepository.findByCategoryIdWithDetails(categoryId).stream()
                .map(ProductResponse::from)
                .toList();
    }

    // @Transactional (not read-only): one transaction for the whole method. If anything fails,
    // nothing is saved: no product without its details or tags.
    @Transactional
    public ProductResponse create(ProductRequest request) {
        Product product = new Product(request.name(), request.price(), request.stock());
        applyRequest(product, request);
        // save() runs the INSERT for the product, and cascade = ALL also saves its details.
        // The rows in product_tags are inserted because Product owns the many-to-many.
        Product saved = productRepository.save(product);
        log.info("Created product '{}' with id {}", saved.getName(), saved.getId());
        return ProductResponse.from(saved);
    }

    // @CacheEvict: remove this product from the cache, so the next read sees the change.
    // (Without it, findById would keep returning the old product.)
    @CacheEvict(cacheNames = "products", key = "#id")
    @Transactional
    public ProductResponse update(Long id, ProductRequest request) {
        Product product = getProduct(id);
        product.setName(request.name());
        product.setPrice(request.price());
        product.setStock(request.stock());
        applyRequest(product, request);
        // No save() call: the product was loaded in this transaction, so Hibernate watches it
        // and writes every change at the end ("dirty checking"). flush() only runs the UPDATE
        // now, so the answer shows the new version and updatedAt.
        productRepository.flush();
        return ProductResponse.from(product);
    }

    // PATCH: change one field and keep the rest (PUT replaces the whole product)
    @CacheEvict(cacheNames = "products", key = "#id")
    @Transactional
    public ProductResponse updatePrice(Long id, BigDecimal price) {
        Product product = getProduct(id);
        product.setPrice(price);
        productRepository.flush();
        return ProductResponse.from(product);
    }

    // Method security: only an ADMIN may delete, whatever the URL rules say. Spring checks it
    // in a proxy before the method runs (like @Transactional), and throws
    // AccessDeniedException otherwise. GlobalExceptionHandler turns that into 403.
    @PreAuthorize("hasRole('ADMIN')")
    @CacheEvict(cacheNames = "products", key = "#id")
    @Transactional
    public void delete(Long id) {
        Product product = getProduct(id);
        // Deletes the product, its details (cascade = ALL) and its rows in product_tags.
        // The category and the tags stay, because other products may use them.
        productRepository.delete(product);
        log.info("Deleted product {}", id);
    }

    private Product getProduct(Long id) {
        return productRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Product", id));
    }

    // The parts that create and update share
    private void applyRequest(Product product, ProductRequest request) {
        Category category = categoryRepository.findById(request.categoryId())
                .orElseThrow(() -> new ResourceNotFoundException("Category", request.categoryId()));
        // Move the product only when its category really changes. Moving takes it out of the
        // old category's product list, and that loads the whole list from the database.
        Category oldCategory = product.getCategory();
        if (oldCategory == null || !oldCategory.getId().equals(category.getId())) {
            category.addProduct(product);   // sets both sides of the one-to-many
        }
        product.setStatus(request.status() == null ? ProductStatus.ACTIVE : request.status());
        // A new details object each time: orphanRemoval deletes the old row on an update
        product.setDetails(new ProductDetails(request.description(), request.manufacturer()));
        product.replaceTags(findOrCreateTags(request.tags()));
    }

    // Tags are shared: reuse a tag that already exists, and create only the new ones
    private Set<Tag> findOrCreateTags(Set<String> names) {
        Set<Tag> tags = new HashSet<>();
        if (names == null) {
            return tags;
        }
        for (String name : names) {
            String cleanName = name.strip().toLowerCase(Locale.ROOT);
            tags.add(tagRepository.findByName(cleanName)
                    .orElseGet(() -> tagRepository.save(new Tag(cleanName))));
        }
        return tags;
    }
}
