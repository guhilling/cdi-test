package de.hilling.junit.cdi.jee;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Produces;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

/**
 * Makes an {@link EntityManager} injectable with {@code @Inject}: a producer field with
 * {@code @PersistenceContext}, as in an application server.
 */
@ApplicationScoped
public class EntityManagerProducer {

    @Produces
    @CompanyUnit
    @PersistenceContext(unitName = "cdi-test-local")
    private EntityManager companyEntityManager;
}
