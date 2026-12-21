package de.hilling.junit.cdi.jpa;

import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.transaction.Transactional;
import jakarta.transaction.UserTransaction;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import de.hilling.junit.cdi.CdiTestJunitExtension;

/**
 * The injected {@link EntityManager} of a JTA unit belongs to the JTA transaction it is used in, like a
 * container-managed, transaction-scoped persistence context.
 */
@ExtendWith(CdiTestJunitExtension.class)
@Transactional(Transactional.TxType.NEVER)
@DisplayName("EntityManager of a JTA unit per transaction")
class TransactionScopedEntityManagerTest {

    @PersistenceContext
    private EntityManager entityManager;

    @Inject
    private ExecutionService executionService;

    @Inject
    private UserTransaction userTransaction;

    @Test
    @DisplayName("REQUIRES_NEW inside a transaction commits on its own")
    void requiresNewInsideOuterTransaction() throws Exception {
        userTransaction.begin();
        UserEntity outer = new UserEntity();
        entityManager.persist(outer);
        entityManager.flush();
        long innerId = executionService.executeRequiresNew(em -> {
            UserEntity inner = new UserEntity();
            em.persist(inner);
            return inner.getId();
        });
        userTransaction.rollback();

        assertTrue(UserTable.contains(innerId), "user of the inner transaction must be stored");
        assertFalse(UserTable.contains(outer.getId()), "user of the rolled back transaction must not be stored");
        assertEquals(1, UserTable.countRows());
    }
}
