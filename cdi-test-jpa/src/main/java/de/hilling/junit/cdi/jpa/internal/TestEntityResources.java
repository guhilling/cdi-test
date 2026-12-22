package de.hilling.junit.cdi.jpa.internal;

import jakarta.enterprise.event.Observes;
import jakarta.enterprise.inject.Instance;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.EntityTransaction;
import jakarta.persistence.PersistenceUnitTransactionType;
import jakarta.transaction.HeuristicMixedException;
import jakarta.transaction.HeuristicRollbackException;
import jakarta.transaction.NotSupportedException;
import jakarta.transaction.RollbackException;
import jakarta.transaction.Status;
import jakarta.transaction.Synchronization;
import jakarta.transaction.SystemException;
import jakarta.transaction.Transaction;
import jakarta.transaction.Transactional;
import jakarta.transaction.UserTransaction;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.junit.jupiter.api.extension.ExtensionContext;

import com.arjuna.ats.jta.TransactionManager;
import com.arjuna.ats.jta.common.jtaPropertyManager;

import de.hilling.junit.cdi.CdiTestException;
import de.hilling.junit.cdi.jpa.DatabaseCleaner;
import de.hilling.junit.cdi.lifecycle.TestEvent;
import de.hilling.junit.cdi.scope.TestScoped;
import de.hilling.junit.cdi.scope.TestState;

/**
 * Track created {@link EntityManager} and {@link EntityTransaction} and dispose of them after Tests.
 * <p>
 * The {@link EntityManager}s handed out behave like container-managed, transaction-scoped ones:
 * </p>
 * <ul>
 *     <li>For a JTA unit, used while the current thread has an active JTA transaction: one {@link EntityManager}
 *     per transaction. It joins the transaction and is closed when the transaction completes.</li>
 *     <li>Otherwise, and always for a resource-local unit: one {@link EntityManager} per thread.</li>
 * </ul>
 * <p>
 * All of them are closed when the test finishes. The database is cleaned when the test starts, before the
 * transaction of the test begins.
 * </p>
 */
@TestScoped
public class TestEntityResources {
    private static final Logger LOG = LoggerFactory.getLogger(TestEntityResources.class);

    private final Map<Owner, EntityManager> entityManagers = new ConcurrentHashMap<>();
    private final List<EntityManager>       created        = new CopyOnWriteArrayList<>();

    @Inject
    private Instance<DatabaseCleaner> databaseCleaners;

    @Inject
    private UserTransaction userTransaction;

    /**
     * Whether cdi-test began the transaction of the current test.
     */
    private boolean transactionBegun;

    /**
     * The {@link EntityManager} for given persistence unit, for the current JTA transaction or the current thread.
     *
     * @param name persistence unit name.
     * @return {@link EntityManager} for given persistence unit.
     */
    public EntityManager resolveEntityManager(String name) {
        EntityManagerFactory factory = resolveEntityManagerFactory(name);
        if (factory.getTransactionType() == PersistenceUnitTransactionType.JTA) {
            Transaction transaction = currentTransaction();
            if (transaction != null) {
                Owner owner = new Owner(name, transaction);
                EntityManager entityManager = entityManagers.get(owner);
                if (entityManager != null) {
                    return entityManager;
                }
                if (isActive(transaction)) {
                    return entityManagers.computeIfAbsent(owner, o -> createForTransaction(o, factory));
                }
            }
        }
        return entityManagers.computeIfAbsent(new Owner(name, Thread.currentThread()),
                                              o -> track(factory.createEntityManager()));
    }

    /**
     * The {@link EntityManagerFactory} for given persistence unit, the same for the whole run.
     *
     * @param name persistence unit name.
     * @return {@link EntityManagerFactory} for given persistence unit.
     */
    public EntityManagerFactory resolveEntityManagerFactory(String name) {
        return PersistenceUnits.getInstance().factory(name);
    }

    private EntityManager createForTransaction(Owner owner, EntityManagerFactory factory) {
        EntityManager entityManager = track(factory.createEntityManager());
        entityManager.joinTransaction();
        jtaPropertyManager.getJTAEnvironmentBean()
                          .getTransactionSynchronizationRegistry()
                          .registerInterposedSynchronization(new Synchronization() {
                              @Override
                              public void beforeCompletion() {
                                  // nothing to do
                              }

                              @Override
                              public void afterCompletion(int status) {
                                  entityManagers.remove(owner, entityManager);
                                  close(entityManager);
                              }
                          });
        return entityManager;
    }

    private EntityManager track(EntityManager entityManager) {
        created.add(entityManager);
        return entityManager;
    }

    private static Transaction currentTransaction() {
        try {
            return TransactionManager.transactionManager().getTransaction();
        } catch (SystemException e) {
            throw new CdiTestException("reading the current transaction failed", e);
        }
    }

    private static boolean isActive(Transaction transaction) {
        try {
            return transaction.getStatus() == Status.STATUS_ACTIVE;
        } catch (SystemException e) {
            throw new CdiTestException("reading the transaction status failed", e);
        }
    }

    /**
     * Clean the database, then begin the transaction of the test.
     * <p>
     * A transaction that is still associated with the thread, left over from before the test, is ended first.
     * </p>
     *
     * @param description only used for triggering observer.
     */
    protected void startTransactions(@Observes @TestEvent(TestState.STARTED) ExtensionContext description) {
        if (status() != Status.STATUS_NO_TRANSACTION) {
            LOG.warn("A transaction from before the test is still associated with the thread, ending it: {}",
                     currentTransaction());
            endAssociation();
        }
        cleanDatabase();
        if (runsInTransaction(description)) {
            try {
                userTransaction.begin();
                transactionBegun = true;
            } catch (NotSupportedException | SystemException e) {
                throw new CdiTestException("Starting user transaction failed", e);
            }
        }
    }

    /**
     * Run the {@link DatabaseCleaner} on every known persistence unit, each with its own short-lived
     * {@link EntityManager}. Without a {@link DatabaseCleaner} nothing is done and no unit is opened.
     * <p>
     * A failure is thrown on, so the test fails.
     * </p>
     */
    private void cleanDatabase() {
        if (databaseCleaners.isUnsatisfied()) {
            return;
        }
        DatabaseCleaner cleaner = databaseCleaners.get();
        PersistenceUnits units = PersistenceUnits.getInstance();
        for (String unitName : units.unitNames()) {
            cleanUnit(unitName, units.factory(unitName), cleaner);
        }
    }

    /**
     * Hand the JDBC connection of the unit to the cleaner, through {@link EntityManager#runWithConnection}.
     * <p>
     * A resource-local unit is cleaned inside a resource-local transaction, because some providers (EclipseLink)
     * hand out the connection only inside a transaction. A JTA unit is cleaned outside of any transaction.
     * </p>
     */
    private static void cleanUnit(String unitName, EntityManagerFactory factory, DatabaseCleaner cleaner) {
        EntityManager entityManager = factory.createEntityManager();
        try {
            if (factory.getTransactionType() == PersistenceUnitTransactionType.RESOURCE_LOCAL) {
                runInTransaction(entityManager, () -> runCleaner(unitName, entityManager, cleaner));
            } else {
                runCleaner(unitName, entityManager, cleaner);
            }
        } catch (RuntimeException e) {
            throw new CdiTestException("cleaning the database of persistence unit " + unitName + " failed", e);
        } finally {
            close(entityManager);
        }
    }

    /**
     * The cleaner commits itself, so it gets the connection with auto-commit off. A JTA unit hands out connections in
     * auto-commit mode outside of a transaction; for these, auto-commit is switched off for the cleaner and on again
     * afterwards, after a rollback if the cleaner failed.
     */
    private static void runCleaner(String unitName, EntityManager entityManager, DatabaseCleaner cleaner) {
        entityManager.<Connection>runWithConnection(connection -> {
            if (connection == null) {
                throw new CdiTestException("persistence unit " + unitName + " gave no JDBC connection");
            }
            if (!connection.getAutoCommit()) {
                cleaner.run(connection);
                return;
            }
            connection.setAutoCommit(false);
            try {
                cleaner.run(connection);
            } catch (SQLException | RuntimeException e) {
                try {
                    connection.rollback();
                } catch (SQLException rollbackFailure) {
                    e.addSuppressed(rollbackFailure);
                }
                throw e;
            } finally {
                connection.setAutoCommit(true);
            }
        });
    }

    private static void runInTransaction(EntityManager entityManager, Runnable work) {
        EntityTransaction transaction = entityManager.getTransaction();
        transaction.begin();
        try {
            work.run();
            transaction.commit();
        } catch (RuntimeException e) {
            try {
                if (transaction.isActive()) {
                    transaction.rollback();
                }
            } catch (RuntimeException rollbackFailure) {
                e.addSuppressed(rollbackFailure);
            }
            throw e;
        }
    }

    protected void finishResources(@Observes @TestEvent(TestState.FINISHING) ExtensionContext description) {
        try {
            finishTransaction();
        } finally {
            closeEntityManagers();
        }
    }

    /**
     * Close what was created after {@link TestState#FINISHING}, for example while beans were destroyed.
     *
     * @param description only used for triggering observer.
     */
    protected void closeRemaining(@Observes @TestEvent(TestState.FINISHED) ExtensionContext description) {
        closeEntityManagers();
    }

    /**
     * End the transaction on the thread, whatever its state. Afterwards no transaction is associated with the thread.
     * <p>
     * The transaction that cdi-test began for the test is committed, or rolled back if it is marked rollback-only.
     * If it was rolled back already, without the test asking for it (for example because it timed out), the test
     * fails. A transaction that a test without a transaction of cdi-test left open is rolled back with a warning.
     * </p>
     */
    private void finishTransaction() {
        boolean begun = transactionBegun;
        transactionBegun = false;
        int status = status();
        if (!begun) {
            if (status != Status.STATUS_NO_TRANSACTION) {
                LOG.warn("Closing open user transaction after test: {}", currentTransaction());
                endAssociation();
            }
            return;
        }
        switch (status) {
            case Status.STATUS_ACTIVE -> commit();
            case Status.STATUS_MARKED_ROLLBACK -> {
                LOG.debug("Rolling back TX marked as rollback");
                endAssociation();
            }
            case Status.STATUS_NO_TRANSACTION ->
                    LOG.warn("No transaction active at the end of the test, though the test runs in one");
            default -> {
                Transaction transaction = currentTransaction();
                endAssociation();
                throw new CdiTestException("The transaction of the test is in status " + statusName(status)
                                           + " at the end of the test: it was rolled back without the test asking"
                                           + " for it, for example because it timed out. Its changes are lost."
                                           + " Transaction: " + transaction);
            }
        }
    }

    private void commit() {
        LOG.debug("Committing TX");
        try {
            userTransaction.commit();
        } catch (SystemException | RollbackException | HeuristicMixedException | HeuristicRollbackException
                 | RuntimeException e) {
            endAssociation();
            throw new CdiTestException("Committing user transaction failed", e);
        }
    }

    /**
     * Roll back the transaction on the thread if that is still possible, and end its association with the thread
     * in any case.
     */
    private static void endAssociation() {
        jakarta.transaction.TransactionManager transactionManager = TransactionManager.transactionManager();
        try {
            int status = transactionManager.getStatus();
            if (status == Status.STATUS_ACTIVE || status == Status.STATUS_MARKED_ROLLBACK) {
                transactionManager.rollback();
            }
        } catch (SystemException | RuntimeException e) {
            LOG.warn("rolling back the transaction on the thread failed", e);
        } finally {
            try {
                if (transactionManager.getTransaction() != null) {
                    transactionManager.suspend();
                }
            } catch (SystemException e) {
                throw new CdiTestException("ending the transaction on the thread failed", e);
            }
        }
    }

    private static int status() {
        try {
            return TransactionManager.transactionManager().getStatus();
        } catch (SystemException e) {
            throw new CdiTestException("reading the transaction status failed", e);
        }
    }

    private static String statusName(int status) {
        return switch (status) {
            case Status.STATUS_ACTIVE -> "ACTIVE";
            case Status.STATUS_MARKED_ROLLBACK -> "MARKED_ROLLBACK";
            case Status.STATUS_PREPARED -> "PREPARED";
            case Status.STATUS_COMMITTED -> "COMMITTED";
            case Status.STATUS_ROLLEDBACK -> "ROLLEDBACK";
            case Status.STATUS_UNKNOWN -> "UNKNOWN";
            case Status.STATUS_NO_TRANSACTION -> "NO_TRANSACTION";
            case Status.STATUS_PREPARING -> "PREPARING";
            case Status.STATUS_COMMITTING -> "COMMITTING";
            case Status.STATUS_ROLLING_BACK -> "ROLLING_BACK";
            default -> String.valueOf(status);
        };
    }

    private void closeEntityManagers() {
        entityManagers.clear();
        for (EntityManager entityManager : created) {
            close(entityManager);
        }
        created.clear();
    }

    private static void close(EntityManager entityManager) {
        try {
            if (entityManager.isOpen()) {
                entityManager.close();
            }
        } catch (RuntimeException e) {
            LOG.warn("closing EntityManager {} failed", entityManager, e);
        }
    }

    /**
     * Whether the test runs in a transaction that cdi-test begins and finishes, read from {@link Transactional} as
     * Jakarta Transactions reads it: {@code REQUIRED}, {@code REQUIRES_NEW} and {@code MANDATORY} mean yes,
     * {@code SUPPORTS}, {@code NOT_SUPPORTED} and {@code NEVER} mean no. Without an annotation the test runs in a
     * transaction.
     *
     * @param description the context of the test.
     * @return true if cdi-test begins a transaction for the test.
     */
    private static boolean runsInTransaction(ExtensionContext description) {
        Transactional annotation = findTransactional(description);
        if (annotation == null) {
            return true;
        }
        return switch (annotation.value()) {
            case REQUIRED, REQUIRES_NEW, MANDATORY -> true;
            case SUPPORTS, NOT_SUPPORTED, NEVER -> false;
        };
    }

    /**
     * The {@link Transactional} that counts for the test, the nearest one wins: the test method, then the test class
     * with its superclasses ({@link Transactional} is {@link java.lang.annotation.Inherited}), then for a
     * {@code @Nested} test the enclosing classes, the innermost first, each with its superclasses.
     */
    private static Transactional findTransactional(ExtensionContext description) {
        Transactional methodAnnotation = description.getRequiredTestMethod().getAnnotation(Transactional.class);
        if (methodAnnotation != null) {
            return methodAnnotation;
        }
        List<Class<?>> classes = new ArrayList<>(description.getEnclosingTestClasses());
        classes.add(description.getRequiredTestClass());
        for (int i = classes.size() - 1; i >= 0; i--) {
            Transactional classAnnotation = classes.get(i).getAnnotation(Transactional.class);
            if (classAnnotation != null) {
                return classAnnotation;
            }
        }
        return null;
    }

    /**
     * Who an {@link EntityManager} belongs to: a JTA transaction or a thread, for one persistence unit.
     */
    private record Owner(String unitName, Object transactionOrThread) {
    }
}
