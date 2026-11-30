package springboot.repository;

import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import springboot.entity.Product;

/**
 * Database access for products, with two ways to avoid the N+1 problem: @EntityGraph and
 * JOIN FETCH.
 *
 * <p>Keywords: JpaRepository, derived query, @EntityGraph, @Query, JOIN FETCH, @Param, N+1
 * problem, paging with Pageable and Page.
 *
 * <p>First written: 2026-11-26.
 */
// The N+1 problem: 1 query loads N products, then using each product's lazy category, details
// and tags runs more queries for every product. 10 products = up to 1 + 30 queries (a category
// that several products share is loaded only once).
// Both fixes below load everything in one query with joins.
public interface ProductRepository extends JpaRepository<Product, Long> {

    // Fix 1, @EntityGraph: "also load these fields in the same query". It works on derived
    // queries too. The name means: find all, ordered by name A to Z.
    @EntityGraph(attributePaths = {"category", "details", "tags"})
    List<Product> findAllByOrderByNameAsc();

    // Derived query: where upper(name) like upper('%text%') order by name
    @EntityGraph(attributePaths = {"category", "details", "tags"})
    List<Product> findByNameContainingIgnoreCaseOrderByNameAsc(String text);

    // Paging: Spring Data adds "offset ... fetch first ... rows" (one page) and runs a second
    // query that counts all the rows (for totalElements and totalPages).
    // The graph loads only the single-value fields. With the tags collection in it, Hibernate
    // can't page in the database: it would load every row and page in memory. The tags of the
    // page are loaded in one extra query instead (default_batch_fetch_size in application.yml).
    @Override
    @EntityGraph(attributePaths = {"category", "details"})
    Page<Product> findAll(Pageable pageable);

    // Fix 2, JOIN FETCH in JPQL: a join that also fills the fields with the joined rows.
    // LEFT JOIN FETCH keeps products with no details or no tags.
    // @Param("categoryId") links the method parameter to :categoryId in the query.
    @Query("""
            select p from Product p
            join fetch p.category c
            left join fetch p.details
            left join fetch p.tags
            where c.id = :categoryId
            order by p.name""")
    List<Product> findByCategoryIdWithDetails(@Param("categoryId") Long categoryId);
}
