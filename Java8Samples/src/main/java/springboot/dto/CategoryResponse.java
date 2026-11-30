package springboot.dto;

/**
 * The JSON the API sends back for a category, with how many products it has.
 * CategoryRepository builds it straight from a JPQL query.
 *
 * <p>Keywords: DTO, record, JPQL constructor expression, projection.
 *
 * <p>First written: 2026-11-26.
 *
 * @param id           the category id
 * @param name         the category name
 * @param productCount how many products are in the category (count(p) in JPQL gives a Long)
 */
public record CategoryResponse(Long id, String name, Long productCount) {
}
