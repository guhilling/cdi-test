package de.hilling.junit.cdi.docs.tutorial;

import jakarta.enterprise.context.ApplicationScoped;

// tag::class[]
@ApplicationScoped
public class MailSender {

    public void send(String to, String text) {
        throw new IllegalStateException("needs a mail server");
    }
}
// end::class[]
