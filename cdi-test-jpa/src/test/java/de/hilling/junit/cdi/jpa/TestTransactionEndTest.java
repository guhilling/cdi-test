package de.hilling.junit.cdi.jpa;

import jakarta.inject.Inject;
import jakarta.transaction.Status;
import jakarta.transaction.SystemException;
import jakarta.transaction.Transactional;
import jakarta.transaction.UserTransaction;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.platform.engine.discovery.DiscoverySelectors.selectClass;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.platform.engine.TestExecutionResult;
import org.junit.platform.testkit.engine.EngineExecutionResults;
import org.junit.platform.testkit.engine.EngineTestKit;

import com.arjuna.ats.jta.TransactionManager;

import de.hilling.junit.cdi.CdiTestException;
import de.hilling.junit.cdi.CdiTestJunitExtension;

/**
 * Whatever state the transaction is in when a test ends, the thread is free of it afterwards, and a transaction that
 * was rolled back without the test asking for it fails the test.
 * <p>
 * The tests run in their own JUnit runs, so their outcome can be checked here.
 * </p>
 */
@DisplayName("End of the transaction of a test")
class TestTransactionEndTest {

    @AfterEach
    void threadIsFree() throws SystemException {
        jakarta.transaction.Transaction left = TransactionManager.transactionManager().getTransaction();
        if (left != null) {
            // free the thread for the other tests, then fail
            TransactionManager.transactionManager().suspend();
        }
        assertNull(left, "no transaction may stay associated with the thread");
    }

    @Test
    @DisplayName("a timed out transaction fails the test")
    void timeoutFailsTest() {
        EngineExecutionResults results = run(TimeoutTest.class);

        results.testEvents().assertStatistics(stats -> stats.started(1).failed(1));
        Throwable thrown = results.testEvents().failed().stream().findFirst()
                                  .flatMap(event -> event.getPayload(TestExecutionResult.class))
                                  .flatMap(TestExecutionResult::getThrowable)
                                  .orElseThrow();
        assertInstanceOf(CdiTestException.class, thrown);
        assertTrue(thrown.getMessage().contains("rolled back"), thrown.getMessage());
    }

    @Test
    @DisplayName("a timed out transaction the test began itself does not stay on the thread")
    void timeoutOfOwnTransaction() {
        run(OwnTimeoutTest.class).testEvents().assertStatistics(stats -> stats.started(1).succeeded(1));
    }

    @Test
    @DisplayName("a transaction left on the thread before the test is ended, the test gets a new one")
    void staleTransactionBeforeTest() throws Exception {
        TransactionManager.transactionManager().begin();

        run(NewTransactionTest.class).testEvents().assertStatistics(stats -> stats.started(1).succeeded(1));
    }

    private static EngineExecutionResults run(Class<?> testClass) {
        return EngineTestKit.engine("junit-jupiter").selectors(selectClass(testClass)).execute();
    }

    /**
     * Run only by the tests above (Surefire skips nested classes).
     */
    @ExtendWith(CdiTestJunitExtension.class)
    static class TimeoutTest {

        @Inject
        private UserTransaction userTransaction;

        @BeforeAll
        static void shortTimeout() throws SystemException {
            TransactionManager.transactionManager().setTransactionTimeout(1);
        }

        @AfterAll
        static void defaultTimeout() throws SystemException {
            TransactionManager.transactionManager().setTransactionTimeout(0);
        }

        @Test
        void waitForTimeout() throws Exception {
            awaitRollback(userTransaction);
        }
    }

    /**
     * Run only by the tests above.
     */
    @ExtendWith(CdiTestJunitExtension.class)
    @Transactional(Transactional.TxType.NEVER)
    static class OwnTimeoutTest {

        @Inject
        private UserTransaction userTransaction;

        @Test
        void waitForTimeout() throws Exception {
            userTransaction.setTransactionTimeout(1);
            try {
                userTransaction.begin();
            } finally {
                userTransaction.setTransactionTimeout(0);
            }
            awaitRollback(userTransaction);
        }
    }

    /**
     * Run only by the tests above.
     */
    @ExtendWith(CdiTestJunitExtension.class)
    static class NewTransactionTest {

        @Inject
        private UserTransaction userTransaction;

        @Test
        void hasActiveTransaction() throws Exception {
            assertEquals(Status.STATUS_ACTIVE, userTransaction.getStatus());
        }
    }

    private static void awaitRollback(UserTransaction userTransaction) throws Exception {
        long end = System.currentTimeMillis() + 10_000;
        while (userTransaction.getStatus() == Status.STATUS_ACTIVE && System.currentTimeMillis() < end) {
            Thread.sleep(50);
        }
        assertTrue(userTransaction.getStatus() != Status.STATUS_ACTIVE, "the transaction must time out");
    }
}
