package de.hilling.junit.cdi.docs.persistence;

import static org.junit.jupiter.api.Assertions.assertEquals;

import de.hilling.junit.cdi.CdiTestJunitExtension;
import jakarta.inject.Inject;
import jakarta.transaction.Status;
import jakarta.transaction.Transactional;
import jakarta.transaction.Transactional.TxType;
import jakarta.transaction.UserTransaction;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

// tag::class[]
@ExtendWith(CdiTestJunitExtension.class)
@Transactional(TxType.NEVER)
class TransactionalRulesTest {

    @Inject
    private UserTransaction userTransaction;

    @Test
    void theClassSaysNever() throws Exception {
        assertEquals(Status.STATUS_NO_TRANSACTION, userTransaction.getStatus());
    }

    @Test
    @Transactional
    void theMethodWins() throws Exception {
        assertEquals(Status.STATUS_ACTIVE, userTransaction.getStatus());
    }

    @Nested
    class Inner {

        @Test
        void theEnclosingClassCounts() throws Exception {
            assertEquals(Status.STATUS_NO_TRANSACTION, userTransaction.getStatus());
        }
    }
}
// end::class[]
