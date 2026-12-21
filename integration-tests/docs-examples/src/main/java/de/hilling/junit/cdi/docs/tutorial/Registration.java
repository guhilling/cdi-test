package de.hilling.junit.cdi.docs.tutorial;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

// tag::class[]
@ApplicationScoped
public class Registration {

    @Inject
    private MailSender mailSender;

    public String welcomeText(String name) {
        return "Welcome, " + name + "!";
    }

    public void register(String name, String email) {
        mailSender.send(email, welcomeText(name));
    }
}
// end::class[]
