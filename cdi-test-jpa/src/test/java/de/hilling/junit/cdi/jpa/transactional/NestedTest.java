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
 * For a {@link Nested} test, the enclosing classes count after the nested class and its superclasses, the nearest
 * one first.
 */
@ExtendWith(CdiTestJunitExtension.class)
@Transactional(TxType.NEVER)
@DisplayName("@Transactional on an enclosing class")
class NestedTest {

    @Inject
    private UserTransaction userTransaction;

    @Test
    @DisplayName("counts for the enclosing class itself")
    void enclosingClass() throws Exception {
        assertEquals(Status.STATUS_NO_TRANSACTION, userTransaction.getStatus());
    }

    @Nested
    @DisplayName("nested class without annotation")
    class WithoutAnnotation {

        @Test
        @DisplayName("takes the enclosing class")
        void enclosingValue() throws Exception {
            assertEquals(Status.STATUS_NO_TRANSACTION, userTransaction.getStatus());
        }

        @Test
        @Transactional
        @DisplayName("the method wins")
        void methodRequired() throws Exception {
            assertEquals(Status.STATUS_ACTIVE, userTransaction.getStatus());
        }
    }

    @Nested
    @Transactional
    @DisplayName("nested class REQUIRED")
    class WithAnnotation {

        @Test
        @DisplayName("the nested class wins")
        void nestedValue() throws Exception {
            assertEquals(Status.STATUS_ACTIVE, userTransaction.getStatus());
        }

        @Nested
        @DisplayName("nested again, without annotation")
        class Deeper {

            @Test
            @DisplayName("takes the nearest enclosing class")
            void nearestEnclosingValue() throws Exception {
                assertEquals(Status.STATUS_ACTIVE, userTransaction.getStatus());
            }
        }
    }

    @Nested
    @DisplayName("nested class with a superclass REQUIRED")
    class WithSuperclass extends RequiredBase {

        @Test
        @DisplayName("the superclass of the nested class wins")
        void superclassValue() throws Exception {
            assertEquals(Status.STATUS_ACTIVE, userTransaction.getStatus());
        }
    }

    @Transactional
    abstract static class RequiredBase {
    }
}
