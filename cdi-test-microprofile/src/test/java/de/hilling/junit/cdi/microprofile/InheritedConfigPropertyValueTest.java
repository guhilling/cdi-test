package de.hilling.junit.cdi.microprofile;

import static org.junit.jupiter.api.Assertions.assertEquals;

import jakarta.inject.Inject;

import org.eclipse.microprofile.config.Config;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import de.hilling.junit.cdi.CdiTestJunitExtension;

/**
 * {@link ConfigPropertyValue} on a superclass and on the enclosing classes of a {@code @Nested} class count. Values of
 * a superclass come first, values of an enclosing class come before those of the nested class, and the method comes
 * last. A later value wins.
 */
@ExtendWith(CdiTestJunitExtension.class)
@ConfigPropertyValue(name = "inherited.overridden", value = "test class")
@ConfigPropertyValue(name = "inherited.outer", value = "test class")
class InheritedConfigPropertyValueTest extends ConfigPropertyValueBase {

    @Inject
    private Config config;

    @Test
    void valuesOfTheSuperclass() {
        assertEquals("base", value("inherited.base"));
        assertEquals("test class", value("inherited.overridden"));
        assertEquals("test class", value("inherited.outer"));
    }

    @Test
    @ConfigPropertyValue(name = "inherited.overridden", value = "method")
    void methodWinsOverTheClasses() {
        assertEquals("base", value("inherited.base"));
        assertEquals("method", value("inherited.overridden"));
    }

    @Nested
    @ConfigPropertyValue(name = "inherited.outer", value = "nested")
    class Inner {

        @Test
        void valuesOfTheEnclosingClassAndItsSuperclass() {
            assertEquals("base", value("inherited.base"));
            assertEquals("test class", value("inherited.overridden"));
            assertEquals("nested", value("inherited.outer"));
        }

        @Nested
        class Innermost {

            @Test
            @ConfigPropertyValue(name = "inherited.overridden", value = "method")
            void valuesOfAllEnclosingClasses() {
                assertEquals("base", value("inherited.base"));
                assertEquals("method", value("inherited.overridden"));
                assertEquals("nested", value("inherited.outer"));
            }
        }
    }

    private String value(String name) {
        return config.getValue(name, String.class);
    }
}
