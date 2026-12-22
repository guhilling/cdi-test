package de.hilling.junit.cdi.docs.configuration;

import static org.junit.jupiter.api.Assertions.assertEquals;

import de.hilling.junit.cdi.microprofile.ConfigPropertyValue;
import jakarta.inject.Inject;
import org.eclipse.microprofile.config.ConfigProvider;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

/**
 * Statement of doc/configuration.md: the values of a superclass and of the enclosing classes of a {@code @Nested}
 * class count, and every way of reading the configuration sees them.
 */
// tag::class[]
@ConfigPropertyValue(name = "mail.retries", value = "5")
class InheritedConfigPropertyValueTest extends ConfigBaseTest {

    @Inject
    private MailSettings settings;

    @Test
    void valuesOfTheSuperclassAndTheClass() {
        assertEquals("base@example.com", settings.getSender());
        assertEquals(5, settings.getRetries());
    }

    @Nested
    @ConfigPropertyValue(name = "mail.sender", value = "inner@example.com")
    class Inner {

        @Test
        void valuesOfTheEnclosingClassCount() {
            assertEquals("inner@example.com", settings.getSender());
            assertEquals(5, settings.getRetries());
            assertEquals("inner@example.com", ConfigProvider.getConfig().getValue("mail.sender", String.class));
        }
    }
}
// end::class[]
