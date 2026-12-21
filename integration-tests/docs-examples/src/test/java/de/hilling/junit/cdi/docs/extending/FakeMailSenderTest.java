package de.hilling.junit.cdi.docs.extending;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;

import de.hilling.junit.cdi.CdiTestJunitExtension;
import de.hilling.junit.cdi.InvocationTargetManager;
import de.hilling.junit.cdi.docs.tutorial.MailSender;
import de.hilling.junit.cdi.docs.tutorial.Registration;
import jakarta.enterprise.inject.Vetoed;
import jakarta.inject.Inject;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

// tag::class[]
@ExtendWith(CdiTestJunitExtension.class)
class FakeMailSenderTest {

    @Inject
    private InvocationTargetManager invocationTargetManager;

    @Inject
    private Registration registration;

    private final FakeMailSender fake = new FakeMailSender();

    @BeforeEach
    void registerFake() {
        invocationTargetManager.addMock(MailSender.class, fake);
    }

    @Test
    void sendsWelcomeMail() {
        registration.register("Ada", "ada@example.com");

        assertEquals(List.of("ada@example.com"), fake.recipients);
    }

    @Vetoed
    static class FakeMailSender extends MailSender {

        private final List<String> recipients = new ArrayList<>();

        @Override
        public void send(String to, String text) {
            recipients.add(to);
        }
    }
}
// end::class[]
