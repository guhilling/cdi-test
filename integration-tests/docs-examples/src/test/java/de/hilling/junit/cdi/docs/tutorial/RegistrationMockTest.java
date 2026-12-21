package de.hilling.junit.cdi.docs.tutorial;

// tag::class[]
import static org.mockito.Mockito.verify;

import de.hilling.junit.cdi.CdiTestJunitExtension;
import jakarta.inject.Inject;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(CdiTestJunitExtension.class)
@ExtendWith(MockitoExtension.class)
class RegistrationMockTest {

    @Mock
    private MailSender mailSender;

    @Inject
    private Registration registration;

    @Test
    void sendsWelcomeMail() {
        registration.register("Ada", "ada@example.com");

        verify(mailSender).send("ada@example.com", "Welcome, Ada!");
    }
}
// end::class[]
