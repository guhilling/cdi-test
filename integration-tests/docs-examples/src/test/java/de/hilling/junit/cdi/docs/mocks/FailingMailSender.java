package de.hilling.junit.cdi.docs.mocks;

import de.hilling.junit.cdi.annotations.ActivatableTestImplementation;
import de.hilling.junit.cdi.docs.tutorial.MailSender;

// tag::class[]
@ActivatableTestImplementation(MailSender.class)
public class FailingMailSender {

    public void send(String to, String text) {
        throw new IllegalStateException("mail server is down");
    }
}
// end::class[]
