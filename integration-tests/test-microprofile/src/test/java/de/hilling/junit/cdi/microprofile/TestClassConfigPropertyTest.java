package de.hilling.junit.cdi.microprofile;

import static org.junit.jupiter.api.Assertions.assertEquals;

import jakarta.inject.Inject;

import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import de.hilling.junit.cdi.CdiTestJunitExtension;

/**
 * A config property that is injected into the test class itself sees the values of {@link ConfigPropertyValue}
 * (issue #233).
 */
@ExtendWith(CdiTestJunitExtension.class)
class TestClassConfigPropertyTest {

    @Inject
    @ConfigProperty(name = "some.string.property")
    private String stringProperty;

    @Test
    void defaultValue() {
        assertEquals("Hello World", stringProperty);
    }

    @Test
    @ConfigPropertyValue(name = "some.string.property", value = "Hello Test")
    void methodValue() {
        assertEquals("Hello Test", stringProperty);
    }

    @Test
    void defaultValueAgain() {
        assertEquals("Hello World", stringProperty);
    }
}
