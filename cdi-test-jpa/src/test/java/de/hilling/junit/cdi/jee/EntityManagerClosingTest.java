package de.hilling.junit.cdi.jee;

import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.junit.jupiter.api.extension.ExtendWith;

import de.hilling.junit.cdi.CdiTestJunitExtension;

/**
 * The {@link EntityManager}s behind the injected proxy are closed: the one of a JTA transaction when the transaction
 * completes, all others when the test finishes.
 */
@ExtendWith(CdiTestJunitExtension.class)
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
@DisplayName("EntityManagers are closed")
class EntityManagerClosingTest {
    private static final long TIMEOUT_SECONDS = 10;

    private static EntityManager ofTestTransaction;
    private static EntityManager ofWorkerThread;

    @PersistenceContext
    private EntityManager entityManager;

    @PersistenceContext(unitName = "cdi-test-localcopy")
    private EntityManager localEntityManager;

    @Inject
    private ExecutionService executionService;

    @Test
    @Order(1)
    @DisplayName("the EntityManager of a REQUIRES_NEW call is closed when the call returns")
    void closedWithTransaction() {
        ofTestTransaction = entityManager.unwrap(EntityManager.class);
        EntityManager inner = executionService.executeRequiresNew(em -> em.unwrap(EntityManager.class));
        assertNotSame(ofTestTransaction, inner);
        assertFalse(inner.isOpen());
        assertTrue(ofTestTransaction.isOpen());
    }

    @Test
    @Order(2)
    @DisplayName("record the EntityManager of a worker thread")
    void recordWorkerThread() throws Exception {
        ExecutorService executor = Executors.newSingleThreadExecutor();
        try {
            ofWorkerThread = executor.submit(() -> localEntityManager.unwrap(EntityManager.class))
                                     .get(TIMEOUT_SECONDS, TimeUnit.SECONDS);
        } finally {
            executor.shutdownNow();
        }
        assertTrue(ofWorkerThread.isOpen());
    }

    @Test
    @Order(3)
    @DisplayName("EntityManagers of earlier tests are closed")
    void closedAfterTest() {
        assertNotNull(ofTestTransaction, "test 1 must run first");
        assertNotNull(ofWorkerThread, "test 2 must run first");
        assertFalse(ofTestTransaction.isOpen());
        assertFalse(ofWorkerThread.isOpen());
    }

    @Test
    @Order(4)
    @DisplayName("the injected EntityManager cannot be closed")
    void injectedCannotBeClosed() {
        assertThrows(IllegalStateException.class, () -> entityManager.close());
        assertTrue(entityManager.isOpen());
    }
}
