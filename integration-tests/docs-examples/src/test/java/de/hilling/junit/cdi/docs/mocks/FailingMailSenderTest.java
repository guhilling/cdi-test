package de.hilling.junit.cdi.docs.mocks;

import static org.junit.jupiter.api.Assertions.assertThrows;

import de.hilling.junit.cdi.CdiTestJunitExtension;
import de.hilling.junit.cdi.docs.tutorial.Registration;
import jakarta.inject.Inject;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

// tag::class[]
@ExtendWith(CdiTestJunitExtension.class)
class FailingMailSenderTest {

    @Inject
    private FailingMailSender failingMailSender;

    @Inject
    private Registration registration;

    @Test
    void registrationFailsWithoutMailServer() {
        assertThrows(IllegalStateException.class, () -> registration.register("Ada", "ada@example.com"));
    }
}
// end::class[]
