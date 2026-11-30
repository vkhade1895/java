package springboot.repository;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import springboot.dto.CategoryResponse;
import springboot.entity.Category;

/**
 * Database access for categories. Spring Data JPA writes the class behind this interface, so
 * there is no implementation to write.
 *
 * <p>Keywords: JpaRepository, derived query, existsBy, @Query, JPQL, LEFT JOIN, GROUP BY,
 * constructor expression (DTO projection).
 *
 * <p>First written: 2026-11-26.
 */
// JpaRepository<Category, Long> = the entity type and the type of its id. It already has
// save, findById, findAll, existsById, count, delete and more.
// No @Repository needed: Spring Data finds and registers repository interfaces by itself.
public interface CategoryRepository extends JpaRepository<Category, Long> {

    // Derived query: Spring Data reads the method name and writes the SQL:
    //   select id from categories where upper(name) = upper(?) fetch first 1 rows only
    // It stops at the first match, so "exists" is cheaper than counting every row.
    boolean existsByNameIgnoreCase(String name);

    // JPQL (queries on entities and fields, not tables and columns) with a LEFT JOIN, so
    // categories with no products are kept with a count of 0. "select new ..." builds the
    // DTO straight from the query: one query for all categories and their counts.
    @Query("""
            select new springboot.dto.CategoryResponse(c.id, c.name, count(p))
            from Category c left join c.products p
            group by c.id, c.name
            order by c.name""")
    List<CategoryResponse> findAllWithProductCount();
}
