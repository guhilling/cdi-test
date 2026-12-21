package de.hilling.junit.cdi.jpa;

import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.PersistenceUnit;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.junit.jupiter.api.extension.ExtendWith;

import de.hilling.junit.cdi.CdiTestJunitExtension;

/**
 * One {@link EntityManagerFactory} per persistence unit for the whole run.
 */
@ExtendWith(CdiTestJunitExtension.class)
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
@DisplayName("EntityManagerFactory lifecycle")
class EntityManagerFactoryLifecycleTest {

    private static EntityManagerFactory factoryOfFirstTest;

    @PersistenceUnit(unitName = "cdi-test")
    private EntityManagerFactory entityManagerFactory;

    @Test
    @Order(1)
    @DisplayName("record the factory")
    void recordFactory() {
        assertNotNull(entityManagerFactory);
        factoryOfFirstTest = entityManagerFactory;
    }

    @Test
    @Order(2)
    @DisplayName("the next test gets the same open factory")
    void sameFactoryInNextTest() {
        assertNotNull(factoryOfFirstTest, "test 1 must run first");
        assertSame(factoryOfFirstTest, entityManagerFactory);
        assertTrue(entityManagerFactory.isOpen());
    }
}
