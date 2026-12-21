package de.hilling.junit.cdi.jpa.transactional;

import jakarta.inject.Inject;
import jakarta.transaction.Status;
import jakarta.transaction.Transactional;
import jakarta.transaction.Transactional.TxType;
import jakarta.transaction.UserTransaction;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import de.hilling.junit.cdi.CdiTestJunitExtension;

/**
 * Each {@link TxType} on a test method: {@code REQUIRED}, {@code REQUIRES_NEW} and {@code MANDATORY} run the test in
 * a transaction, {@code SUPPORTS}, {@code NOT_SUPPORTED} and {@code NEVER} run it without one. Without the annotation
 * the test runs in a transaction.
 */
@ExtendWith(CdiTestJunitExtension.class)
@DisplayName("@Transactional on a test method")
class TxTypeOnMethodTest {

    @Inject
    private UserTransaction userTransaction;

    @Test
    @DisplayName("none: transaction")
    void withoutAnnotation() throws Exception {
        assertEquals(Status.STATUS_ACTIVE, userTransaction.getStatus());
    }

    @Test
    @Transactional
    @DisplayName("default (REQUIRED): transaction")
    void defaultValue() throws Exception {
        assertEquals(Status.STATUS_ACTIVE, userTransaction.getStatus());
    }

    @Test
    @Transactional(TxType.REQUIRED)
    @DisplayName("REQUIRED: transaction")
    void required() throws Exception {
        assertEquals(Status.STATUS_ACTIVE, userTransaction.getStatus());
    }

    @Test
    @Transactional(TxType.REQUIRES_NEW)
    @DisplayName("REQUIRES_NEW: transaction")
    void requiresNew() throws Exception {
        assertEquals(Status.STATUS_ACTIVE, userTransaction.getStatus());
    }

    @Test
    @Transactional(TxType.MANDATORY)
    @DisplayName("MANDATORY: transaction")
    void mandatory() throws Exception {
        assertEquals(Status.STATUS_ACTIVE, userTransaction.getStatus());
    }

    @Test
    @Transactional(TxType.SUPPORTS)
    @DisplayName("SUPPORTS: no transaction")
    void supports() throws Exception {
        assertEquals(Status.STATUS_NO_TRANSACTION, userTransaction.getStatus());
    }

    @Test
    @Transactional(TxType.NOT_SUPPORTED)
    @DisplayName("NOT_SUPPORTED: no transaction")
    void notSupported() throws Exception {
        assertEquals(Status.STATUS_NO_TRANSACTION, userTransaction.getStatus());
    }

    @Test
    @Transactional(TxType.NEVER)
    @DisplayName("NEVER: no transaction")
    void never() throws Exception {
        assertEquals(Status.STATUS_NO_TRANSACTION, userTransaction.getStatus());
    }
}
