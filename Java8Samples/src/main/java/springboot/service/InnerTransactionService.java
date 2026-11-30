package springboot.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import springboot.entity.Category;
import springboot.repository.CategoryRepository;

/**
 * The "inner" methods for traps 5 and 6 in TransactionTrapsService. They are in a separate
 * bean, so the calls go through the Spring proxy and their @Transactional settings work.
 *
 * <p>Keywords: @Transactional, propagation, REQUIRES_NEW, REQUIRED, nested transaction calls.
 *
 * <p>First written: 2026-12-01.
 */
@Service
public class InnerTransactionService {

    private final CategoryRepository categoryRepository;

    public InnerTransactionService(CategoryRepository categoryRepository) {
        this.categoryRepository = categoryRepository;
    }

    // REQUIRES_NEW: pause the caller's transaction, start a new one, and commit it when this
    // method ends, whatever happens to the caller later. Uses a second database connection.
    // Typical use: an audit log that must be kept even when the main work fails.
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void saveInNewTransaction(String name) {
        categoryRepository.save(new Category(name));
    }

    // REQUIRED (the default): join the caller's transaction. One transaction, so if this
    // method throws, the whole transaction is marked "rollback-only".
    @Transactional
    public void saveThenThrow(String name) {
        categoryRepository.save(new Category(name));
        throw new IllegalStateException("The inner step failed");
    }
}
