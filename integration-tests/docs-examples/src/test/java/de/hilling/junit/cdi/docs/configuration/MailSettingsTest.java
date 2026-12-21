package de.hilling.junit.cdi.docs.configuration;

import static org.junit.jupiter.api.Assertions.assertEquals;

import de.hilling.junit.cdi.CdiTestJunitExtension;
import de.hilling.junit.cdi.microprofile.ConfigPropertyValue;
import jakarta.inject.Inject;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

// tag::class[]
@ExtendWith(CdiTestJunitExtension.class)
@ConfigPropertyValue(name = "mail.sender", value = "test@example.com")
class MailSettingsTest {

    @Inject
    private MailSettings settings;

    @Test
    void valueOfTheClass() {
        assertEquals("test@example.com", settings.getSender());
        assertEquals(3, settings.getRetries());
    }

    @Test
    @ConfigPropertyValue(name = "mail.sender", value = "other@example.com")
    @ConfigPropertyValue(name = "mail.retries", value = "0")
    void valuesOfTheMethod() {
        assertEquals("other@example.com", settings.getSender());
        assertEquals(0, settings.getRetries());
    }

    @Test
    void valueOfTheClassAgain() {
        assertEquals("test@example.com", settings.getSender());
        assertEquals(3, settings.getRetries());
    }
}
// end::class[]
