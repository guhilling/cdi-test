package de.hilling.junit.cdi.docs.configuration;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import org.eclipse.microprofile.config.inject.ConfigProperty;

// tag::class[]
@ApplicationScoped
public class MailSettings {

    @Inject
    @ConfigProperty(name = "mail.sender")
    private String sender;

    @Inject
    @ConfigProperty(name = "mail.retries")
    private Integer retries;

    public String getSender() {
        return sender;
    }

    public Integer getRetries() {
        return retries;
    }
}
// end::class[]
