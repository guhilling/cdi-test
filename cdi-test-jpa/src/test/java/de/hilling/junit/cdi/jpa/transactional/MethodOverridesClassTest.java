package de.hilling.junit.cdi.jpa.transactional;

import jakarta.inject.Inject;
import jakarta.transaction.Status;
import jakarta.transaction.Transactional;
import jakarta.transaction.Transactional.TxType;
import jakarta.transaction.UserTransaction;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import de.hilling.junit.cdi.CdiTestJunitExtension;

/**
 * The annotation on the test method overrides the one on the test class.
 */
@ExtendWith(CdiTestJunitExtension.class)
@DisplayName("@Transactional on method and class")
class MethodOverridesClassTest {

    @Nested
    @Transactional(TxType.NEVER)
    @DisplayName("class NEVER")
    class ClassNever {

        @Inject
        private UserTransaction userTransaction;

        @Test
        @DisplayName("method none: no transaction")
        void classValue() throws Exception {
            assertEquals(Status.STATUS_NO_TRANSACTION, userTransaction.getStatus());
        }

        @Test
        @Transactional(TxType.REQUIRES_NEW)
        @DisplayName("method REQUIRES_NEW: transaction")
        void methodRequiresNew() throws Exception {
            assertEquals(Status.STATUS_ACTIVE, userTransaction.getStatus());
        }

        @Test
        @Transactional
        @DisplayName("method REQUIRED: transaction")
        void methodRequired() throws Exception {
            assertEquals(Status.STATUS_ACTIVE, userTransaction.getStatus());
        }
    }

    @Nested
    @Transactional(TxType.REQUIRES_NEW)
    @DisplayName("class REQUIRES_NEW")
    class ClassRequiresNew {

        @Inject
        private UserTransaction userTransaction;

        @Test
        @DisplayName("method none: transaction")
        void classValue() throws Exception {
            assertEquals(Status.STATUS_ACTIVE, userTransaction.getStatus());
        }

        @Test
        @Transactional(TxType.NEVER)
        @DisplayName("method NEVER: no transaction")
        void methodNever() throws Exception {
            assertEquals(Status.STATUS_NO_TRANSACTION, userTransaction.getStatus());
        }
    }

    @Nested
    @Transactional
    @DisplayName("class REQUIRED")
    class ClassRequired {

        @Inject
        private UserTransaction userTransaction;

        @Test
        @DisplayName("method none: transaction")
        void classValue() throws Exception {
            assertEquals(Status.STATUS_ACTIVE, userTransaction.getStatus());
        }

        @Test
        @Transactional(TxType.SUPPORTS)
        @DisplayName("method SUPPORTS: no transaction")
        void methodSupports() throws Exception {
            assertEquals(Status.STATUS_NO_TRANSACTION, userTransaction.getStatus());
        }
    }
}
