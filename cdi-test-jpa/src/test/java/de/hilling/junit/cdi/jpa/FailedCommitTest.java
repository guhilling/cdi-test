package de.hilling.junit.cdi.jpa;

import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.transaction.RollbackException;
import jakarta.transaction.Status;
import jakarta.transaction.SystemException;
import jakarta.transaction.Transaction;
import jakarta.transaction.UserTransaction;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.platform.engine.discovery.DiscoverySelectors.selectClass;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.platform.engine.TestExecutionResult;
import org.junit.platform.testkit.engine.EngineTestKit;

import com.arjuna.ats.jta.TransactionManager;

import de.hilling.junit.cdi.CdiTestException;
import de.hilling.junit.cdi.CdiTestJunitExtension;

/**
 * The transaction of the test fails when cdi-test commits it at the end of the test: the test fails, the thread is
 * free of the transaction, and the next test starts clean.
 * <p>
 * The commit fails for real: the test persists a user whose name is longer than its column, and the insert runs only
 * when the provider flushes at commit. The scenario runs in its own JUnit run, so its outcome can be checked here;
 * rows are counted with plain JDBC.
 * </p>
 */
@DisplayName("A failing commit of the test transaction")
class FailedCommitTest {

    private static final String TOO_LONG = "x".repeat(300);

    private static Map<String, TestExecutionResult> results;

    @AfterEach
    void threadIsFree() throws SystemException {
        Transaction left = TransactionManager.transactionManager().getTransaction();
        if (left != null) {
            // free the thread for the other tests, then fail
            TransactionManager.transactionManager().suspend();
        }
        assertNull(left, "no transaction may stay associated with the thread");
    }

    @Test
    @DisplayName("fails the test with the cause of the failed commit")
    void failsTheTest() {
        TestExecutionResult result = runScenario().get("failAtCommit()");
        assertEquals(TestExecutionResult.Status.FAILED, result.getStatus());
        Throwable thrown = result.getThrowable().orElseThrow();
        assertInstanceOf(CdiTestException.class, thrown);
        assertEquals("Committing user transaction failed", thrown.getMessage());
        assertTrue(causes(thrown).stream().anyMatch(RollbackException.class::isInstance),
                   "the RollbackException of the commit must be in the cause chain: " + causes(thrown));
    }

    @Test
    @DisplayName("the next test gets a new transaction and commits")
    void nextTestStartsClean() throws Exception {
        TestExecutionResult result = runScenario().get("afterFailedCommit()");
        assertEquals(TestExecutionResult.Status.SUCCESSFUL, result.getStatus(),
                     () -> "the next test did not start clean: " + result.getThrowable()
                                                                       .map(Throwable::toString)
                                                                       .orElse(""));
        assertEquals(1, UserTable.countRows(), "only the user of the next test is stored");
    }

    private static Map<String, TestExecutionResult> runScenario() {
        if (results == null) {
            results = EngineTestKit.engine("junit-jupiter")
                                   .selectors(selectClass(Scenario.class))
                                   .execute()
                                   .testEvents()
                                   .finished()
                                   .stream()
                                   .collect(Collectors.toMap(e -> e.getTestDescriptor().getDisplayName(),
                                                             e -> e.getRequiredPayload(TestExecutionResult.class)));
        }
        return results;
    }

    private static List<Throwable> causes(Throwable throwable) {
        List<Throwable> causes = new ArrayList<>();
        for (Throwable t = throwable; t != null && !causes.contains(t); t = t.getCause()) {
            causes.add(t);
        }
        return causes;
    }

    /**
     * Run only by the tests above (Surefire skips nested classes).
     */
    @ExtendWith(CdiTestJunitExtension.class)
    @TestMethodOrder(MethodOrderer.OrderAnnotation.class)
    static class Scenario {

        private static Transaction transactionOfFirst;

        @PersistenceContext
        private EntityManager entityManager;

        @Inject
        private UserTransaction userTransaction;

        @Test
        @Order(1)
        void failAtCommit() throws Exception {
            transactionOfFirst = TransactionManager.transactionManager().getTransaction();
            UserEntity user = new UserEntity();
            user.setName(TOO_LONG);
            // no flush: the insert, and its failure, come with the commit at the end of the test
            entityManager.persist(user);
        }

        @Test
        @Order(2)
        void afterFailedCommit() throws Exception {
            assertEquals(Status.STATUS_ACTIVE, userTransaction.getStatus());
            Transaction transaction = TransactionManager.transactionManager().getTransaction();
            assertTrue(transaction != null && !transaction.equals(transactionOfFirst),
                       "the test needs a new transaction, not the one of the failed commit");
            assertEquals(0, UserTable.countRows(), "the user of the failed commit must not be stored");
            UserEntity user = new UserEntity();
            user.setName("stored");
            entityManager.persist(user);
        }
    }
}
