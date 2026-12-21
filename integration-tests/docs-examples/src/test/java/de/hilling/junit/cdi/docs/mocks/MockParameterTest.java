package de.hilling.junit.cdi.docs.mocks;

import static org.mockito.Mockito.verify;

import de.hilling.junit.cdi.CdiTestJunitExtension;
import de.hilling.junit.cdi.docs.tutorial.MailSender;
import de.hilling.junit.cdi.docs.tutorial.Registration;
import jakarta.inject.Inject;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(CdiTestJunitExtension.class)
@ExtendWith(MockitoExtension.class)
class MockParameterTest {

    @Inject
    private Registration registration;

    // tag::method[]
    @Test
    void sendsWelcomeMail(@Mock MailSender mailSender) {
        registration.register("Ada", "ada@example.com");

        verify(mailSender).send("ada@example.com", "Welcome, Ada!");
    }
    // end::method[]
}
