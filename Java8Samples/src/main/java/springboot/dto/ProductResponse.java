package springboot.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import springboot.entity.Product;
import springboot.entity.ProductDetails;
import springboot.entity.ProductStatus;
import springboot.entity.Tag;

/**
 * The JSON the API sends back for a product. Built from the entity inside the service's
 * transaction, so the lazy fields can still be loaded.
 *
 * <p>Keywords: DTO, record, static factory method, entity to DTO mapping.
 *
 * <p>First written: 2026-11-26.
 *
 * @param id           the product id
 * @param name         the product name
 * @param price        the price
 * @param stock        how many are in stock
 * @param status       ACTIVE or DISCONTINUED
 * @param category     the category name (many-to-one)
 * @param description  from ProductDetails (one-to-one)
 * @param manufacturer from ProductDetails (one-to-one)
 * @param tags         the tag names, sorted (many-to-many)
 * @param version      the @Version number: it goes up by 1 on every update
 * @param createdAt    when the product was created
 * @param updatedAt    when it was last changed
 */
// Never return the entity itself: Jackson would follow product -> category -> products ->
// product ... forever, lazy fields would fail after the transaction, and every column would
// become part of the API.
public record ProductResponse(Long id, String name, BigDecimal price, int stock,
                              ProductStatus status, String category, String description,
                              String manufacturer, List<String> tags, Long version,
                              Instant createdAt, Instant updatedAt) {

    public static ProductResponse from(Product product) {
        ProductDetails details = product.getDetails();
        List<String> tagNames = product.getTags().stream().map(Tag::getName).sorted().toList();
        return new ProductResponse(product.getId(), product.getName(), product.getPrice(),
                product.getStock(), product.getStatus(), product.getCategory().getName(),
                details == null ? null : details.getDescription(),
                details == null ? null : details.getManufacturer(),
                tagNames, product.getVersion(), product.getCreatedAt(), product.getUpdatedAt());
    }
}
