package de.hilling.junit.cdi.jpa;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Produces;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

/**
 * Makes the {@link EntityManager} of the unit {@code cdi-test-unit} injectable with {@code @Inject}: a producer field
 * with {@code @PersistenceContext}, as in an application server. cdi-test manages and closes the EntityManager.
 */
@ApplicationScoped
public class EntityManagerTestProducer {

    @Produces
    @PersistenceContext(unitName = "cdi-test-unit")
    private EntityManager entityManager;
}
