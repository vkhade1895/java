package springboot.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.IOException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import springboot.repository.CategoryRepository;

/**
 * Shows each @Transactional trap in TransactionTrapsService: it calls the method, then checks
 * whether the saved category is still in the database.
 *
 * <p>Keywords: @SpringBootTest, @AutoConfigureTestDatabase, @ActiveProfiles, rollback, checked
 * exception, rollbackFor, self-invocation, integration test.
 *
 * <p>First written: 2026-11-26.
 */
// @SpringBootTest: starts the whole app (every bean, real proxies and real transactions).
// Slower than a slice test, but the traps only show up with real Spring proxies.
// @AutoConfigureTestDatabase: use an in-memory database instead of the file in
// application.yml, so tests never touch your saved data.
// @ActiveProfiles("test"): any profile other than dev, so no sample data is loaded.
// The test itself has no @Transactional, so each service call commits or rolls back for real.
@SpringBootTest
@AutoConfigureTestDatabase
@ActiveProfiles("test")
class TransactionTrapsTest {

    @Autowired
    private TransactionTrapsService traps;

    @Autowired
    private CategoryRepository categoryRepository;

    @Test
    void anUncheckedExceptionRollsBack() {
        assertThatThrownBy(() -> traps.saveThenThrowUnchecked("Trap 1"))
                .isInstanceOf(IllegalStateException.class);
        assertThat(saved("Trap 1")).isFalse();
    }

    @Test
    void aCheckedExceptionCommitsByDefault() {
        assertThatThrownBy(() -> traps.saveThenThrowChecked("Trap 2"))
                .isInstanceOf(IOException.class);
        assertThat(saved("Trap 2")).isTrue();     // the trap: the save was kept
    }

    @Test
    void rollbackForAlsoRollsBackACheckedException() {
        assertThatThrownBy(() -> traps.saveThenThrowCheckedWithRollbackFor("Trap 2 fixed"))
                .isInstanceOf(IOException.class);
        assertThat(saved("Trap 2 fixed")).isFalse();
    }

    @Test
    void aCaughtExceptionCommits() {
        traps.saveThenCatch("Trap 3");             // no exception comes out
        assertThat(saved("Trap 3")).isTrue();
    }

    @Test
    void aCallFromTheSameClassSkipsTheTransaction() {
        assertThatThrownBy(() -> traps.callFromSameClass("Trap 4"))
                .isInstanceOf(IllegalStateException.class);
        assertThat(saved("Trap 4")).isTrue();     // the trap: nothing was rolled back
    }

    private boolean saved(String categoryName) {
        return categoryRepository.existsByNameIgnoreCase(categoryName);
    }
}
