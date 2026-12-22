package de.hilling.junit.cdi.microprofile;

import static org.junit.jupiter.api.Assertions.assertEquals;

import jakarta.inject.Inject;

import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.junit.jupiter.api.extension.ExtendWith;

import de.hilling.junit.cdi.CdiTestJunitExtension;

/**
 * A config property that is injected into the test class itself sees the values of {@link ConfigPropertyValue}
 * (issue #233), and only in the test that sets them. The order of the tests matters here.
 */
@ExtendWith(CdiTestJunitExtension.class)
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class TestClassConfigPropertyTest {

    @Inject
    @ConfigProperty(name = "some.string.property")
    private String stringProperty;

    @Test
    @Order(1)
    void defaultValue() {
        assertEquals("Hello World", stringProperty);
    }

    @Test
    @Order(2)
    @ConfigPropertyValue(name = "some.string.property", value = "Hello Test")
    void methodValue() {
        assertEquals("Hello Test", stringProperty);
    }

    @Test
    @Order(3)
    void defaultValueAgain() {
        assertEquals("Hello World", stringProperty);
    }
}
