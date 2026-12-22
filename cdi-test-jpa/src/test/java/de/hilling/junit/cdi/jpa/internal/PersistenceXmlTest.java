package de.hilling.junit.cdi.jpa.internal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Reads the units of {@code src/test/resources/META-INF/persistence.xml}.
 */
@DisplayName("persistence.xml")
class PersistenceXmlTest {

    @Test
    @DisplayName("JTA unit with its properties")
    void jtaUnit() {
        PersistenceXml.Unit unit = PersistenceXml.find("cdi-test").orElseThrow();
        assertTrue(unit.jta());
        assertNull(unit.jtaDataSource());
        assertEquals("jdbc:h2:mem:test", unit.property("jakarta.persistence.jdbc.url"));
    }

    @Test
    @DisplayName("resource-local unit")
    void resourceLocalUnit() {
        assertFalse(PersistenceXml.find("cdi-test-local").orElseThrow().jta());
    }

    @Test
    @DisplayName("unknown unit")
    void unknownUnit() {
        assertTrue(PersistenceXml.find("no-such-unit").isEmpty());
    }
}
