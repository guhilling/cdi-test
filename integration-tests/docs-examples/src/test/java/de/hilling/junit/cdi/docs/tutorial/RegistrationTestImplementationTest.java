package de.hilling.junit.cdi.docs.tutorial;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;

import de.hilling.junit.cdi.CdiTestJunitExtension;
import jakarta.inject.Inject;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

// tag::class[]
@ExtendWith(CdiTestJunitExtension.class)
class RegistrationTestImplementationTest {

    @Inject
    private RecordingMailSender mailSender;

    @Inject
    private Registration registration;

    @Test
    void sendsWelcomeMail() {
        registration.register("Ada", "ada@example.com");

        assertEquals(List.of("ada@example.com"), mailSender.getRecipients());
    }
}
// end::class[]
