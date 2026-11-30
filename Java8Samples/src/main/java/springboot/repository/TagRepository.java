package springboot.repository;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import springboot.entity.Tag;

/**
 * Database access for tags.
 *
 * <p>Keywords: JpaRepository, derived query, findBy, Optional.
 *
 * <p>First written: 2026-11-26.
 */
public interface TagRepository extends JpaRepository<Tag, Long> {

    // Derived query: select * from tags where name = ?
    // Optional, because the tag may not exist yet
    Optional<Tag> findByName(String name);
}
