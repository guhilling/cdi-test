package de.hilling.junit.cdi.docs.configuration;

import static org.junit.jupiter.api.Assertions.assertEquals;

import de.hilling.junit.cdi.microprofile.ConfigPropertyValue;
import jakarta.inject.Inject;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

/**
 * Statement of docs/configuration.md: only the annotations of the test class itself and of the test method count, not
 * those of a superclass or of the enclosing class of a {@code @Nested} class.
 */
@ConfigPropertyValue(name = "mail.retries", value = "5")
class IgnoredConfigPropertyValueTest extends ConfigBaseTest {

    @Inject
    private MailSettings settings;

    @Test
    void annotationOfTheSuperclassIsIgnored() {
        assertEquals("noreply@example.com", settings.getSender());
        assertEquals(5, settings.getRetries());
    }

    @Nested
    @ConfigPropertyValue(name = "mail.sender", value = "inner@example.com")
    class Inner {

        @Test
        void annotationOfTheEnclosingClassIsIgnored() {
            assertEquals("inner@example.com", settings.getSender());
            assertEquals(3, settings.getRetries());
        }
    }
}
