package de.hilling.junit.cdi.jpa;

import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.TransactionRequiredException;
import jakarta.transaction.Transactional;
import jakarta.transaction.UserTransaction;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.function.Executable;

import de.hilling.junit.cdi.CdiTestJunitExtension;

/**
 * The injected {@link EntityManager} of a JTA unit, used while the thread has no JTA transaction.
 * <p>
 * As for a container-managed, transaction-scoped persistence context (Jakarta Persistence 3.2: the interface
 * {@link EntityManager} and section 7.6.2), operations that change the database or lock need a transaction and throw
 * {@link TransactionRequiredException} without one. Reading works. The {@link EntityManager} that serves the thread
 * outside of transactions does not keep entities across a JTA transaction on that thread, so it sees what the
 * transaction committed. Rows are checked with plain JDBC.
 * </p>
 */
@ExtendWith(CdiTestJunitExtension.class)
@Transactional(Transactional.TxType.NEVER)
@DisplayName("EntityManager of a JTA unit without a transaction")
class JtaUnitWithoutTransactionTest {

    @PersistenceContext
    private EntityManager entityManager;

    @PersistenceContext(unitName = "cdi-test-localcopy")
    private EntityManager localEntityManager;

    @Inject
    private ExecutionService executionService;

    @Inject
    private UserTransaction userTransaction;

    @Test
    @DisplayName("persist throws TransactionRequiredException and stores nothing")
    void persistThrows() throws Exception {
        TransactionRequiredException thrown = assertRequiresTransaction(
                () -> entityManager.persist(new UserEntity()));
        assertTrue(thrown.getMessage().contains("cdi-test"), "the message names the unit: " + thrown.getMessage());
        assertTrue(thrown.getMessage().contains("@Transactional"), "the message says what to do: "
                                                                   + thrown.getMessage());
        assertEquals(0, UserTable.countRows());
    }

    @Test
    @DisplayName("persist in a transaction marked rollback-only, as first use, throws TransactionRequiredException")
    void persistInRollbackOnlyTransactionThrows() throws Exception {
        userTransaction.begin();
        try {
            userTransaction.setRollbackOnly();
            TransactionRequiredException thrown = assertRequiresTransaction(
                    () -> entityManager.persist(new UserEntity()));
            assertTrue(thrown.getMessage().contains("MARKED_ROLLBACK"), thrown.getMessage());
        } finally {
            userTransaction.rollback();
        }
    }

    @Test
    @DisplayName("merge throws TransactionRequiredException")
    void mergeThrows() {
        assertRequiresTransaction(() -> entityManager.merge(new UserEntity()));
    }

    @Test
    @DisplayName("remove throws TransactionRequiredException")
    void removeThrows() throws Exception {
        UserEntity user = entityManager.find(UserEntity.class, storeUser("Ada"));
        assertRequiresTransaction(() -> entityManager.remove(user));
        assertTrue(UserTable.contains(user.getId()));
    }

    @Test
    @DisplayName("flush throws TransactionRequiredException")
    void flushThrows() {
        assertRequiresTransaction(() -> entityManager.flush());
    }

    @Test
    @DisplayName("refresh throws TransactionRequiredException")
    void refreshThrows() {
        UserEntity user = entityManager.find(UserEntity.class, storeUser("Ada"));
        assertRequiresTransaction(() -> entityManager.refresh(user));
    }

    @Test
    @DisplayName("lock throws TransactionRequiredException")
    void lockThrows() {
        UserEntity user = entityManager.find(UserEntity.class, storeUser("Ada"));
        assertRequiresTransaction(() -> entityManager.lock(user, LockModeType.PESSIMISTIC_WRITE));
    }

    @Test
    @DisplayName("find with a lock throws TransactionRequiredException")
    void findWithLockThrows() {
        long id = storeUser("Ada");
        assertRequiresTransaction(() -> entityManager.find(UserEntity.class, id, LockModeType.PESSIMISTIC_WRITE));
    }

    @Test
    @DisplayName("reading works")
    void readingWorks() {
        long id = storeUser("Ada");
        assertNotNull(entityManager.find(UserEntity.class, id));
        assertNotNull(entityManager.find(UserEntity.class, id, LockModeType.NONE));
        assertEquals(1, entityManager.createNamedQuery("findAllUserEntity", UserEntity.class)
                                     .getResultList().size());
    }

    @Test
    @DisplayName("find after a REQUIRED call sees the change it committed")
    void findSeesChangeOfTransaction() throws Exception {
        long id = storeUser("old");
        assertEquals("old", entityManager.find(UserEntity.class, id).getName());

        executionService.executeRequired(em -> {
            em.find(UserEntity.class, id).setName("new");
            return null;
        });
        assertEquals("new", UserTable.name(id), "the transaction committed the change");

        assertEquals("new", entityManager.find(UserEntity.class, id).getName(),
                     "find must not return the entity loaded before the transaction");
    }

    @Test
    @DisplayName("find after a transaction of the test sees the row it removed")
    void findSeesRemovalOfOwnTransaction() throws Exception {
        long id = storeUser("Ada");
        assertNotNull(entityManager.find(UserEntity.class, id));

        userTransaction.begin();
        entityManager.remove(entityManager.find(UserEntity.class, id));
        userTransaction.commit();
        assertFalse(UserTable.contains(id), "the transaction removed the row");

        assertNull(entityManager.find(UserEntity.class, id),
                     "find must not return the entity loaded before the transaction");
    }

    @Test
    @DisplayName("a resource-local unit accepts persist outside of a JTA transaction, as before")
    void resourceLocalUnitUnchanged() throws Exception {
        assertDoesNotThrow(() -> localEntityManager.persist(new UserEntity()));
        localEntityManager.getTransaction().begin();
        localEntityManager.getTransaction().commit();
        assertEquals(1, UserTable.countRows());
    }

    private long storeUser(String name) {
        return executionService.executeRequiresNew(em -> {
            UserEntity user = new UserEntity();
            user.setName(name);
            em.persist(user);
            return user.getId();
        });
    }

    private static TransactionRequiredException assertRequiresTransaction(Executable executable) {
        return assertThrows(TransactionRequiredException.class, executable);
    }
}
