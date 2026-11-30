package springboot.service;

import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import springboot.dto.CategoryRequest;
import springboot.dto.CategoryResponse;
import springboot.entity.Category;
import springboot.exception.DuplicateResourceException;
import springboot.repository.CategoryRepository;

/**
 * The business logic for categories: list them with their product counts, and create new ones
 * with unique names.
 *
 * <p>Keywords: @Service, @Transactional, readOnly, business rule, 409 Conflict.
 *
 * <p>First written: 2026-11-26.
 */
@Service
@Transactional(readOnly = true)
public class CategoryService {

    private final CategoryRepository categoryRepository;

    public CategoryService(CategoryRepository categoryRepository) {
        this.categoryRepository = categoryRepository;
    }

    public List<CategoryResponse> findAll() {
        return categoryRepository.findAllWithProductCount();
    }

    @Transactional
    public CategoryResponse create(CategoryRequest request) {
        String name = request.name().strip();
        // Check first, for a clear 409 answer. Two requests at the same moment could both pass
        // this check; then the UNIQUE column still stops the second one, but only for the exact
        // same name: it is case-sensitive, so "Books" and "books" could both be saved.
        if (categoryRepository.existsByNameIgnoreCase(name)) {
            throw new DuplicateResourceException("Category '" + name + "' already exists");
        }
        Category saved = categoryRepository.save(new Category(name));
        return new CategoryResponse(saved.getId(), saved.getName(), 0L);
    }
}
