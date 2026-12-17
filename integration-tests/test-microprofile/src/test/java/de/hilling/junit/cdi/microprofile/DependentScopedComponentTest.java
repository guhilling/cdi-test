package de.hilling.junit.cdi.microprofile;

import jakarta.inject.Inject;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import de.hilling.junit.cdi.CdiTestJunitExtension;

/**
 * A dependent scoped bean that is injected into the test class sees the values of {@link ConfigPropertyValue}
 * (issue #233).
 */
@ExtendWith(CdiTestJunitExtension.class)
class DependentScopedComponentTest {

    @Inject
    private DependentScopedComponent dependentScopedComponent;

    @Test
    void testDefaultValue() {
        assertEquals("Hello World", dependentScopedComponent.getStringProperty());
    }

    @Test
    @ConfigPropertyValue(name = "some.string.property", value = "Hello Test")
    void testTestCaseAnnotatedValue() {
        assertEquals("Hello Test", dependentScopedComponent.getStringProperty());
    }
}