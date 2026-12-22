package de.hilling.junit.cdi.docs.persistence;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import de.hilling.junit.cdi.CdiTestJunitExtension;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.transaction.Status;
import jakarta.transaction.Transactional;
import jakarta.transaction.UserTransaction;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

/**
 * Statements of doc/persistence.md that have no example on the page.
 */
@ExtendWith(CdiTestJunitExtension.class)
class TestTransactionTest {

    @Inject
    private UserTransaction userTransaction;

    @PersistenceContext(unitName = "members")
    private EntityManager entityManager;

    @Test
    void testRunsInAJtaTransaction() throws Exception {
        assertEquals(Status.STATUS_ACTIVE, userTransaction.getStatus());
    }

    @Test
    @Transactional
    void requiredStartsOne() throws Exception {
        assertEquals(Status.STATUS_ACTIVE, userTransaction.getStatus());
    }

    @Test
    @Transactional(Transactional.TxType.MANDATORY)
    void mandatoryStartsOne() throws Exception {
        assertEquals(Status.STATUS_ACTIVE, userTransaction.getStatus());
    }

    @Test
    @Transactional(Transactional.TxType.SUPPORTS)
    void supportsStartsNone() throws Exception {
        assertEquals(Status.STATUS_NO_TRANSACTION, userTransaction.getStatus());
    }

    @Test
    @Transactional(Transactional.TxType.REQUIRES_NEW)
    void requiresNewStartsOneToo() throws Exception {
        assertEquals(Status.STATUS_ACTIVE, userTransaction.getStatus());
    }

    @Test
    @Transactional(Transactional.TxType.NEVER)
    void neverOnTheMethodStartsNone() throws Exception {
        assertEquals(Status.STATUS_NO_TRANSACTION, userTransaction.getStatus());
    }

    @Test
    void injectedEntityManagerCannotBeClosed() {
        assertThrows(IllegalStateException.class, () -> entityManager.close());
    }
}
