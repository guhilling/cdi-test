package de.hilling.junit.cdi.microprofile;

import static org.junit.jupiter.api.Assertions.assertEquals;

import jakarta.inject.Inject;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import de.hilling.junit.cdi.CdiTestJunitExtension;

/**
 * {@link ConfigPropertyValue} on a superclass and on the enclosing class of a {@code @Nested} test count.
 */
@ExtendWith(CdiTestJunitExtension.class)
@ConfigPropertyValue(name = "some.integer.property", value = "7")
class InheritedConfigPropertyValueTest extends ConfigPropertyValueBase {

    @Inject
    private ControllerService controllerService;

    @Test
    void valueOfTheTestClass() {
        assertEquals(7, controllerService.getIntegerProperty());
    }

    @Test
    void valueOfTheSuperclass() {
        assertEquals("value of the base class", controllerService.getStringProperty());
    }

    @Nested
    class Inner {
        @Test
        void valueOfTheEnclosingClass() {
            assertEquals(7, controllerService.getIntegerProperty());
            assertEquals("value of the base class", controllerService.getStringProperty());
        }
    }
}

@ConfigPropertyValue(name = "some.string.property", value = "value of the base class")
abstract class ConfigPropertyValueBase {
}
