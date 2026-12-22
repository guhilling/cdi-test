package de.hilling.junit.cdi.docs.mocks;

import static org.junit.jupiter.api.Assertions.assertThrows;

import de.hilling.junit.cdi.CdiTestJunitExtension;
import de.hilling.junit.cdi.docs.tutorial.Registration;
import jakarta.inject.Inject;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

/**
 * Statement of doc/mocks.md: a test implementation injected into the enclosing class is active in a {@code @Nested}
 * test.
 */
@ExtendWith(CdiTestJunitExtension.class)
class NestedTestImplementationTest {

    @Inject
    private FailingMailSender failingMailSender;

    @Inject
    private Registration registration;

    @Nested
    class Inner {

        @Test
        void testImplementationOfTheEnclosingClassIsActive() {
            assertThrows(IllegalStateException.class, () -> registration.register("Ada", "ada@example.com"));
        }
    }
}
