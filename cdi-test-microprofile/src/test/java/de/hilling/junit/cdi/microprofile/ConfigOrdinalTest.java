package de.hilling.junit.cdi.microprofile;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.eclipse.microprofile.config.ConfigProvider;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import de.hilling.junit.cdi.CdiTestJunitExtension;

/**
 * A value of {@link ConfigPropertyValue} wins over {@code microprofile-config.properties} and over system properties.
 */
@ExtendWith(CdiTestJunitExtension.class)
class ConfigOrdinalTest {

    @BeforeAll
    static void setSystemProperty() {
        System.setProperty("sysprop.value", "from system property");
    }

    @AfterAll
    static void clearSystemProperty() {
        System.clearProperty("sysprop.value");
    }

    @Test
    void systemPropertyWinsOverFile() {
        assertEquals("from system property", value("sysprop.value"));
    }

    @Test
    @ConfigPropertyValue(name = "sysprop.value", value = "from test")
    void testValueWinsOverSystemProperty() {
        assertEquals("from test", value("sysprop.value"));
    }

    @Test
    @ConfigPropertyValue(name = "file.value", value = "from test")
    void testValueWinsOverFile() {
        assertEquals("from test", value("file.value"));
    }

    private static String value(String name) {
        return ConfigProvider.getConfig().getValue(name, String.class);
    }
}
