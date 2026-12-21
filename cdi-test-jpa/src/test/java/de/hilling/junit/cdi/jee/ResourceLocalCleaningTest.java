package de.hilling.junit.cdi.jee;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.junit.jupiter.api.extension.ExtendWith;

import de.hilling.junit.cdi.CdiTestJunitExtension;

/**
 * The {@link de.hilling.junit.cdi.jee.jpa.DatabaseCleaner} also cleans a resource-local unit.
 * <p>
 * Only the resource-local unit {@code cdi-test-local} uses the database {@code test-local}, so an empty table at
 * test start shows that this unit was cleaned.
 * </p>
 */
@ExtendWith(CdiTestJunitExtension.class)
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
@DisplayName("Database cleaning of a resource-local unit")
class ResourceLocalCleaningTest {
    private static final String URL = "jdbc:h2:mem:test-local";

    @PersistenceContext(unitName = "cdi-test-local")
    private EntityManager entityManager;

    @Test
    @Order(1)
    @DisplayName("store a company for the next test")
    void storeCompanyForNextTest() throws Exception {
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
