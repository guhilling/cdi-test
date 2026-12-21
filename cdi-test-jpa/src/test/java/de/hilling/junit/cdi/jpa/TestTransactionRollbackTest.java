package de.hilling.junit.cdi.jpa;

import jakarta.inject.Inject;
import jakarta.transaction.Status;
import jakarta.transaction.UserTransaction;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import de.hilling.junit.cdi.CdiTestJunitExtension;

/**
 * A test may mark the transaction of the test rollback-only. It is rolled back when the test finishes; committing it
 * would fail the test.
 */
@ExtendWith(CdiTestJunitExtension.class)
@DisplayName("Transaction of the test")
class TestTransactionRollbackTest {

    @Inject
    private UserService userService;

    @Inject
    private UserTransaction userTransaction;

    @Test
    @DisplayName("marked rollback-only, the test still finishes")
    void markRollbackOnly() throws Exception {
        assertEquals(Status.STATUS_ACTIVE, userTransaction.getStatus());
        userService.storeUser(new UserEntity());
        userTransaction.setRollbackOnly();
        assertEquals(Status.STATUS_MARKED_ROLLBACK, userTransaction.getStatus());
    }
}
