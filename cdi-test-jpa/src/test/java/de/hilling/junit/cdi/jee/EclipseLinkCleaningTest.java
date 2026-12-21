package de.hilling.junit.cdi.jee;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;

import org.eclipse.persistence.jpa.JpaEntityManager;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.junit.jupiter.api.extension.ExtendWith;

import de.hilling.junit.cdi.CdiTestJunitExtension;

/**
 * The {@link de.hilling.junit.cdi.jee.jpa.DatabaseCleaner} also cleans a unit with EclipseLink as provider.
 * <p>
 * EclipseLink hands out the JDBC connection only inside a transaction. Only the unit {@code cdi-test-eclipselink}
 * uses the database {@code test-eclipselink}, so an empty table at test start shows that this unit was cleaned.
 * </p>
 */
@ExtendWith(CdiTestJunitExtension.class)
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
@DisplayName("Database cleaning with EclipseLink")
class EclipseLinkCleaningTest {
    private static final String URL = "jdbc:h2:mem:test-eclipselink";

    @PersistenceContext(unitName = "cdi-test-eclipselink")
    private EntityManager entityManager;

    @Test
    @Order(1)
    @DisplayName("store a company with EclipseLink for the next test")
    void storeCompanyForNextTest() throws Exception {
        assertInstanceOf(JpaEntityManager.class, entityManager.getDelegate(), "provider must be EclipseLink");
        entityManager.getTransaction().begin();
        entityManager.persist(new CompanyEntity());
        entityManager.getTransaction().commit();
        assertEquals(1, TableRows.count(URL, "CompanyEntity"));
    }

    @Test
    @Order(2)
    @DisplayName("the company is gone when the next test starts")
    void cleanAtTestStart() throws Exception {
        assertEquals(0, TableRows.count(URL, "CompanyEntity"));
    }
}
