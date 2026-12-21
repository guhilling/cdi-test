package de.hilling.junit.cdi.docs.configuration;

import static org.junit.jupiter.api.Assertions.assertEquals;

import de.hilling.junit.cdi.CdiTestJunitExtension;
import de.hilling.junit.cdi.microprofile.ConfigPropertyValue;
import jakarta.inject.Inject;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

/**
 * Statement of docs/configuration.md: a value of {@link ConfigPropertyValue} wins over a system property.
 */
@ExtendWith(CdiTestJunitExtension.class)
@ConfigPropertyValue(name = "mail.sender", value = "test@example.com")
class ConfigPriorityTest {

    @Inject
    private MailSettings settings;

    @BeforeAll
    static void setSystemProperties() {
        System.setProperty("mail.sender", "system@example.com");
        System.setProperty("mail.retries", "9");
    }

    @AfterAll
    static void clearSystemProperties() {
        System.clearProperty("mail.sender");
        System.clearProperty("mail.retries");
    }

    @Test
    void valueOfTheTestWinsOverSystemProperty() {
        assertEquals("test@example.com", settings.getSender());
        assertEquals(9, settings.getRetries());
    }
}
