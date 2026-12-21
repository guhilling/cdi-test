package de.hilling.junit.cdi.jpa.transactional;

import jakarta.transaction.Status;
import jakarta.transaction.Transactional;
import jakarta.transaction.Transactional.TxType;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import de.hilling.junit.cdi.CdiTestJunitExtension;

/**
 * {@link Transactional} is {@link java.lang.annotation.Inherited}: the annotation of a superclass counts for the test
 * class, as for beans.
 */
@ExtendWith(CdiTestJunitExtension.class)
@DisplayName("@Transactional on a superclass of the test")
class SuperclassTest extends WithoutTransactionBase {

    @Test
    @DisplayName("counts for the test class")
    void superclassValue() throws Exception {
        assertEquals(Status.STATUS_NO_TRANSACTION, userTransaction.getStatus());
    }

    @Test
    @Transactional(TxType.REQUIRED)
    @DisplayName("is overridden by the method")
    void methodRequired() throws Exception {
        assertEquals(Status.STATUS_ACTIVE, userTransaction.getStatus());
    }

}
