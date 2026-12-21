package de.hilling.junit.cdi.jee;

import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import jakarta.transaction.UserTransaction;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.junit.jupiter.api.extension.ExtendWith;

import de.hilling.junit.cdi.CdiTestJunitExtension;

/**
 * The {@link de.hilling.junit.cdi.jee.jpa.DatabaseCleaner} runs when a test starts, not when an
 * {@link jakarta.persistence.EntityManager} is used for the first time.
 * <p>
 * The test class injects no {@code EntityManager} itself. The beans that do are created lazily, at their first call.
 * </p>
 */
@ExtendWith(CdiTestJunitExtension.class)
@Transactional(Transactional.TxType.NEVER)
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
@DisplayName("Database cleaning at test start")
class DatabaseCleaningTest {

    @Inject
    private UserService userService;

    @Inject
    private ExecutionService executionService;

    @Inject
    private UserTransaction userTransaction;

    @Test
    @Order(1)
    @DisplayName("store a user for the next test")
    void storeUserForNextTest() throws Exception {
        storeUser();
        assertEquals(1, UserTable.countRows());
    }

    @Test
    @Order(2)
    @DisplayName("database is clean in a test that uses no EntityManager")
    void cleanWithoutEntityManager() throws Exception {
        assertEquals(0, UserTable.countRows());
    }

    @Test
    @Order(3)
    @DisplayName("first use of a second unit in the middle of a test keeps committed data")
    void firstUseOfSecondUnitKeepsData() throws Exception {
        long id = storeUser();
        assertTrue(UserTable.contains(id));

        // first use of unit cdi-test-localcopy (same database) in this test
        UserEntity found = executionService.executeTxNeverLocal(em -> em.find(UserEntity.class, id));

        assertNotNull(found, "user committed before must still be there");
        assertTrue(UserTable.contains(id));
    }

    private long storeUser() throws Exception {
        userTransaction.begin();
        UserEntity user = new UserEntity();
        userService.storeUser(user);
        userTransaction.commit();
        return user.getId();
    }
}
