package de.hilling.junit.cdi.docs.mocks;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import de.hilling.junit.cdi.CdiTestJunitExtension;
import de.hilling.junit.cdi.docs.tutorial.MailSender;
import de.hilling.junit.cdi.docs.tutorial.Registration;
import jakarta.inject.Inject;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

// tag::class[]
@ExtendWith(CdiTestJunitExtension.class)
class MockInBeforeEachTest {

    @Inject
    private Registration registration;

    private MailSender mailSender;

    @BeforeEach
    void createMock() {
        mailSender = mock(MailSender.class);
    }

    @Test
    void sendsWelcomeMail() {
        registration.register("Ada", "ada@example.com");

        verify(mailSender).send("ada@example.com", "Welcome, Ada!");
    }
}
// end::class[]
