package de.hilling.junit.cdi.jpa.transactional;

import jakarta.transaction.Status;
import jakarta.transaction.Transactional;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import de.hilling.junit.cdi.CdiTestJunitExtension;

/**
 * The annotation on the test class overrides the one on its superclass.
 */
@ExtendWith(CdiTestJunitExtension.class)
@Transactional
@DisplayName("@Transactional on the test class and on its superclass")
class SubclassOverridesSuperclassTest extends WithoutTransactionBase {

    @Test
    @DisplayName("the test class wins")
    void classValue() throws Exception {
        assertEquals(Status.STATUS_ACTIVE, userTransaction.getStatus());
    }
}
