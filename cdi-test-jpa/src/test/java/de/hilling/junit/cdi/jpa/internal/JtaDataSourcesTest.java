package de.hilling.junit.cdi.jpa.internal;

import java.sql.Connection;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import de.hilling.junit.cdi.CdiTestException;
import io.agroal.api.AgroalDataSource;

/**
 * Which units get a data source of cdi-test.
 */
@DisplayName("JTA data source of cdi-test")
class JtaDataSourcesTest {
    private static final String URL = "jdbc:h2:mem:jta-data-sources-test";

    @Test
    @DisplayName("for a JTA unit with a JDBC URL")
    void jtaUnitWithUrl() throws Exception {
        try (AgroalDataSource dataSource = JtaDataSources.create(jtaUnit(Map.of("jakarta.persistence.jdbc.url", URL)))) {
            assertNotNull(dataSource);
            try (Connection connection = dataSource.getConnection()) {
                assertTrue(connection.getAutoCommit(), "outside of a transaction a connection is in auto-commit mode");
            }
        }
    }

    @Test
    @DisplayName("for a JTA unit with the Hibernate names of the settings")
    void hibernateNames() throws Exception {
        try (AgroalDataSource dataSource = JtaDataSources.create(
                jtaUnit(Map.of("hibernate.connection.url", URL, "hibernate.connection.driver_class", "org.h2.Driver")))) {
            assertNotNull(dataSource);
        }
    }

    @Test
    @DisplayName("not for a resource-local unit")
    void resourceLocal() {
        assertNull(JtaDataSources.create(
                new PersistenceXml.Unit("local", false, null, Map.of("jakarta.persistence.jdbc.url", URL))));
    }

    @Test
    @DisplayName("not for a JTA unit with a jta-data-source")
    void ownDataSource() {
        assertNull(JtaDataSources.create(
                new PersistenceXml.Unit("jndi", true, "java:/MyDs", Map.of("jakarta.persistence.jdbc.url", URL))));
    }

    @Test
    @DisplayName("not for a JTA unit with a connection provider of its own")
    void ownConnectionProvider() {
        assertNull(JtaDataSources.create(jtaUnit(Map.of("jakarta.persistence.jdbc.url", URL,
                                                        "hibernate.connection.provider_class", "my.Provider"))));
    }

    @Test
    @DisplayName("not for a JTA unit without a JDBC URL")
    void withoutUrl() {
        assertNull(JtaDataSources.create(jtaUnit(Map.of())));
    }

    @Test
    @DisplayName("fails for an unknown driver class")
    void unknownDriver() {
        assertThrows(CdiTestException.class, () -> JtaDataSources.create(
                jtaUnit(Map.of("jakarta.persistence.jdbc.url", URL, "jakarta.persistence.jdbc.driver", "no.such.Driver"))));
    }

    private static PersistenceXml.Unit jtaUnit(Map<String, String> properties) {
        return new PersistenceXml.Unit("unit", true, null, properties);
    }
}
