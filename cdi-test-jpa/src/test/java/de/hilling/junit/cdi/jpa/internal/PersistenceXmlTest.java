package de.hilling.junit.cdi.jpa.internal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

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
    @DisplayName("all units, in the order of the file")
    void allUnits() {
        assertEquals(List.of("cdi-test", "cdi-test-second-jta", "cdi-test-localcopy", "cdi-test-local",
                             "cdi-test-eclipselink", "cdi-test-eclipselink-jta"),
                     PersistenceXml.all().stream().map(PersistenceXml.Unit::name).toList());
    }

    @Test
    @DisplayName("the JTA units with a JDBC URL get a data source of cdi-test")
    void unitsWithDataSource() {
        assertEquals(List.of("cdi-test", "cdi-test-second-jta", "cdi-test-eclipselink-jta"),
                     PersistenceXml.all().stream()
                                   .filter(unit -> JtaDataSources.url(unit) != null)
                                   .map(PersistenceXml.Unit::name)
                                   .toList());
    }

    @Test
    @DisplayName("unknown unit")
    void unknownUnit() {
        assertTrue(PersistenceXml.find("no-such-unit").isEmpty());
    }
}
