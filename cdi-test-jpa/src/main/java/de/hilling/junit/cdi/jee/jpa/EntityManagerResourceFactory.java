package de.hilling.junit.cdi.jee.jpa;

import jakarta.persistence.EntityManager;

import org.jboss.weld.injection.spi.ResourceReference;
import org.jboss.weld.injection.spi.ResourceReferenceFactory;

/**
 * Supplies the {@link EntityManager} for a {@code @PersistenceContext} injection point.
 * <p>
 * The same proxy is injected everywhere; see {@link TransactionScopedEntityManager}.
 * </p>
 */
public class EntityManagerResourceFactory implements ResourceReferenceFactory<EntityManager> {

    private final EntityManager entityManager;

    public EntityManagerResourceFactory(String persistenceUnit) {
        this.entityManager = TransactionScopedEntityManager.create(persistenceUnit);
    }

    @Override
    public ResourceReference<EntityManager> createResource() {
        return new ResourceReference<>() {
            @Override
            public EntityManager getInstance() {
                return entityManager;
            }

            @Override
            public void release() {
                // the EntityManagers behind the proxy are closed by TestEntityResources
            }
        };
    }
}
