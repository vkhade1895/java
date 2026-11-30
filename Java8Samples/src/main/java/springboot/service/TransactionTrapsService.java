package springboot.service;

import java.io.IOException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import springboot.entity.Category;
import springboot.repository.CategoryRepository;

/**
 * The common @Transactional traps, one small method each. Every method saves a category and
 * then fails; TransactionTrapsTest checks whether the save was kept. Only for study: the REST
 * API doesn't use this class.
 *
 * <p>Keywords: @Transactional, rollback, checked vs unchecked exception, rollbackFor, caught
 * exception, self-invocation, Spring proxy, REQUIRES_NEW, rollback-only,
 * UnexpectedRollbackException.
 *
 * <p>First written: 2026-11-26.
 */
// How @Transactional works: Spring wraps this bean in a proxy. Other beans call the proxy,
// which starts a transaction, calls the real method, then commits, or rolls back if the method
// threw an unchecked exception. So @Transactional works only when the call goes through the
// proxy, and never on private methods (a proxy can't override them).
@Service
public class TransactionTrapsService {

    private static final Logger log = LoggerFactory.getLogger(TransactionTrapsService.class);

    private final CategoryRepository categoryRepository;
    private final InnerTransactionService innerTransactionService;

    public TransactionTrapsService(CategoryRepository categoryRepository,
                                   InnerTransactionService innerTransactionService) {
        this.categoryRepository = categoryRepository;
        this.innerTransactionService = innerTransactionService;
    }

    // 1. Works as expected: an unchecked exception (RuntimeException) rolls everything back.
    @Transactional
    public void saveThenThrowUnchecked(String name) {
        categoryRepository.save(new Category(name));
        throw new IllegalStateException("Failed after the save");
    }

    // 2. Trap: a checked exception does NOT roll back by default. The save is committed.
    @Transactional
    public void saveThenThrowChecked(String name) throws IOException {
        categoryRepository.save(new Category(name));
        throw new IOException("A checked exception after the save");
    }

    // 2. Fix: rollbackFor = Exception.class rolls back for checked exceptions too
    @Transactional(rollbackFor = Exception.class)
    public void saveThenThrowCheckedWithRollbackFor(String name) throws IOException {
        categoryRepository.save(new Category(name));
        throw new IOException("A checked exception after the save");
    }

    // 3. Trap: the exception is caught inside the method, so the proxy never sees it and
    // commits. Fix: rethrow it, or don't catch it here.
    @Transactional
    public void saveThenCatch(String name) {
        categoryRepository.save(new Category(name));
        try {
            failingStep();
        } catch (IllegalStateException e) {
            log.warn("Caught and ignored: {}", e.getMessage());
        }
    }

    // 4. Trap: a call to another method of the same class (this.method()) skips the proxy, so
    // @Transactional on saveThenThrowUnchecked is ignored. The repository's save() commits on
    // its own, and the exception has nothing to roll back.
    // Fix: put the @Transactional method in another bean and call that bean.
    public void callFromSameClass(String name) {
        saveThenThrowUnchecked(name);
    }

    // 5. REQUIRES_NEW: the inner save runs in its own transaction and is committed at once. So
    // it stays, even though this outer transaction then fails and rolls back its own save.
    @Transactional
    public void outerFailsAfterAnInnerNewTransaction(String outerName, String innerName) {
        categoryRepository.save(new Category(outerName));
        innerTransactionService.saveInNewTransaction(innerName);
        throw new IllegalStateException("The outer step failed");
    }

    // 6. Trap "rollback-only": the inner method joins THIS transaction (REQUIRED) and throws, so
    // Spring marks the whole transaction as rollback-only. Catching the exception here doesn't
    // help: at the end Spring rolls everything back and throws UnexpectedRollbackException.
    // Fix: let the exception go up, or use REQUIRES_NEW for the inner step if it may fail alone.
    @Transactional
    public void catchAnErrorFromAJoinedTransaction(String outerName, String innerName) {
        categoryRepository.save(new Category(outerName));
        try {
            innerTransactionService.saveThenThrow(innerName);
        } catch (IllegalStateException e) {
            log.warn("Caught: {}", e.getMessage());
        }
    }

    private void failingStep() {
        throw new IllegalStateException("A step that failed");
    }
}
