package de.hilling.junit.cdi.jpa;

import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.transaction.Transactional;
import jakarta.transaction.UserTransaction;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.platform.engine.discovery.DiscoverySelectors.selectClass;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.platform.testkit.engine.EngineTestKit;

import de.hilling.junit.cdi.CdiTestJunitExtension;

/**
 * Rows that a JTA unit has flushed are gone when the transaction is rolled back, and stay when it is committed.
 * <p>
 * Each test runs in its own JUnit run; the rows are counted afterwards with plain JDBC, so no
 * {@link EntityManager} and no {@link DatabaseCleaner} is involved.
 * </p>
 */
@DisplayName("Flushed rows of a JTA unit")
class RollbackAfterFlushTest {

    @Test
    @DisplayName("are gone when the test transaction is rolled back")
    void rollbackOnlyTest() throws Exception {
        run(RollbackOnlyTest.class);
        assertEquals(0, UserTable.countRows(), "the flushed row of the rolled back test transaction must be gone");
    }

    @Test
    @DisplayName("are gone when the test rolls back its own transaction")
    void rollbackOwnTransaction() throws Exception {
        run(RollbackOwnTransactionTest.class);
        assertEquals(0, UserTable.countRows(), "the flushed row of the rolled back transaction must be gone");
    }

    @Test
    @DisplayName("stay when the test transaction is committed")
    void committedTest() throws Exception {
        run(CommitTest.class);
        assertEquals(1, UserTable.countRows(), "the row of the committed test transaction must be stored");
    }

    private static void run(Class<?> testClass) {
        EngineTestKit.engine("junit-jupiter")
                     .selectors(selectClass(testClass))
                     .execute()
                     .testEvents()
                     .assertStatistics(stats -> stats.started(1).succeeded(1));
    }

    /**
     * Run only by the tests above (Surefire skips nested classes).
     */
    @ExtendWith(CdiTestJunitExtension.class)
    static class RollbackOnlyTest {

        @PersistenceContext
        private EntityManager entityManager;

        @Inject
        private UserTransaction userTransaction;

        @Test
        void flushThenMarkRollbackOnly() throws Exception {
            entityManager.persist(new UserEntity());
            entityManager.flush();
            userTransaction.setRollbackOnly();
        }
    }

    /**
     * Run only by the tests above.
     */
    @ExtendWith(CdiTestJunitExtension.class)
    @Transactional(Transactional.TxType.NEVER)
    static class RollbackOwnTransactionTest {

        @PersistenceContext
        private EntityManager entityManager;

        @Inject
        private UserTransaction userTransaction;

        @Test
        void flushThenRollback() throws Exception {
            userTransaction.begin();
            entityManager.persist(new UserEntity());
            entityManager.flush();
            userTransaction.rollback();
        }
    }

    /**
     * Run only by the tests above.
     */
    @ExtendWith(CdiTestJunitExtension.class)
    static class CommitTest {

        @PersistenceContext
        private EntityManager entityManager;

        @Test
        void flushAndCommit() {
            entityManager.persist(new UserEntity());
            entityManager.flush();
        }
    }
}
