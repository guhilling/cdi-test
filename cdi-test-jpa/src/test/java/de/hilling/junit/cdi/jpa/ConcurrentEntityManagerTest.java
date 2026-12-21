package de.hilling.junit.cdi.jpa;

import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.transaction.Transactional;
import jakarta.transaction.UserTransaction;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import de.hilling.junit.cdi.CdiTestJunitExtension;

/**
 * One test that uses the injected {@link EntityManager} of one persistence unit from two threads (issue #552).
 * <p>
 * The threads are ordered with latches, so every run takes the same path. The test thread itself has no transaction.
 * </p>
 */
@ExtendWith(CdiTestJunitExtension.class)
@Transactional(Transactional.TxType.NEVER)
@DisplayName("EntityManager used by two threads in one test (#552)")
class ConcurrentEntityManagerTest {
    private static final long TIMEOUT_SECONDS = 10;

    @PersistenceContext(unitName = "cdi-test-localcopy")
    private EntityManager localEntityManager;

    @PersistenceContext
    private EntityManager jtaEntityManager;

    @Inject
    private UserTransaction userTransaction;

    private ExecutorService executor;

    @BeforeEach
    void startExecutor() {
        executor = Executors.newFixedThreadPool(2);
    }

    @AfterEach
    void stopExecutor() throws InterruptedException {
        executor.shutdownNow();
        assertTrue(executor.awaitTermination(TIMEOUT_SECONDS, TimeUnit.SECONDS));
    }

    @Test
    @DisplayName("each thread works with its own EntityManager")
    void eachThreadHasItsOwnEntityManager() throws Exception {
        Object testThreadDelegate = localEntityManager.getDelegate();
        CyclicBarrier bothThreadsRunning = new CyclicBarrier(2);

        Future<Object> first = executor.submit(() -> {
            bothThreadsRunning.await(TIMEOUT_SECONDS, TimeUnit.SECONDS);
            return localEntityManager.getDelegate();
        });
        Future<Object> second = executor.submit(() -> {
            bothThreadsRunning.await(TIMEOUT_SECONDS, TimeUnit.SECONDS);
            return localEntityManager.getDelegate();
        });
        Object firstDelegate = first.get(TIMEOUT_SECONDS, TimeUnit.SECONDS);
        Object secondDelegate = second.get(TIMEOUT_SECONDS, TimeUnit.SECONDS);

        assertNotSame(firstDelegate, secondDelegate);
        assertNotSame(testThreadDelegate, firstDelegate);
        assertNotSame(testThreadDelegate, secondDelegate);
    }

    @Test
    @DisplayName("two threads with overlapping resource-local transactions both commit")
    void overlappingResourceLocalTransactions() throws Exception {
        localEntityManager.getDelegate();
        CountDownLatch firstBegun = new CountDownLatch(1);
        CountDownLatch secondDone = new CountDownLatch(1);

        Future<Long> first = executor.submit(() -> {
            try {
                localEntityManager.getTransaction().begin();
                UserEntity user = new UserEntity();
                localEntityManager.persist(user);
                firstBegun.countDown();
                await(secondDone);
                localEntityManager.getTransaction().commit();
                return user.getId();
            } finally {
                firstBegun.countDown();
            }
        });
        Future<Long> second = executor.submit(() -> {
            try {
                await(firstBegun);
                localEntityManager.getTransaction().begin();
                UserEntity user = new UserEntity();
                localEntityManager.persist(user);
                localEntityManager.getTransaction().commit();
                return user.getId();
            } finally {
                secondDone.countDown();
            }
        });
        long secondId = second.get(TIMEOUT_SECONDS, TimeUnit.SECONDS);
        long firstId = first.get(TIMEOUT_SECONDS, TimeUnit.SECONDS);

        assertNotEquals(firstId, secondId);
        assertEquals(2, UserTable.countRows());
    }

    @Test
    @DisplayName("two threads with overlapping JTA transactions: rollback in one, commit in the other")
    void overlappingJtaTransactions() throws Exception {
        jtaEntityManager.getDelegate();
        CountDownLatch firstPersisted = new CountDownLatch(1);
        CountDownLatch secondDone = new CountDownLatch(1);

        Future<Long> first = executor.submit(() -> {
            try {
                userTransaction.begin();
                UserEntity user = new UserEntity();
                jtaEntityManager.persist(user);
                jtaEntityManager.flush();
                firstPersisted.countDown();
                await(secondDone);
                userTransaction.rollback();
                return user.getId();
            } finally {
                firstPersisted.countDown();
            }
        });
        Future<Long> second = executor.submit(() -> {
            try {
                await(firstPersisted);
                userTransaction.begin();
                UserEntity user = new UserEntity();
                jtaEntityManager.persist(user);
                userTransaction.commit();
                return user.getId();
            } finally {
                secondDone.countDown();
            }
        });
        long secondId = second.get(TIMEOUT_SECONDS, TimeUnit.SECONDS);
        long firstId = first.get(TIMEOUT_SECONDS, TimeUnit.SECONDS);

        assertTrue(UserTable.contains(secondId), "committed user must be stored");
        assertFalse(UserTable.contains(firstId), "rolled back user must not be stored");
        assertEquals(1, UserTable.countRows());
    }

    private static void await(CountDownLatch latch) throws InterruptedException {
        if (!latch.await(TIMEOUT_SECONDS, TimeUnit.SECONDS)) {
            throw new IllegalStateException("other thread did not arrive in time");
        }
    }
}
