package de.hilling.junit.cdi.jee.jpa;

import jakarta.persistence.EntityManagerFactory;

import org.jboss.weld.injection.spi.ResourceReference;
import org.jboss.weld.injection.spi.ResourceReferenceFactory;

/**
 * Supplies the {@link EntityManagerFactory} for a {@code @PersistenceUnit} injection point.
 * <p>
 * There is one factory per unit for the whole run; see {@link PersistenceUnits}. Releasing the injection does not
 * close it, because other beans and later tests use the same factory.
 * </p>
 */
public class EntityManagerFactoryResourceFactory implements ResourceReferenceFactory<EntityManagerFactory> {

    private final String persistenceUnit;

    public EntityManagerFactoryResourceFactory(String persistenceUnit) {
        this.persistenceUnit = persistenceUnit;
    }

    @Override
    public ResourceReference<EntityManagerFactory> createResource() {
        return new ResourceReference<>() {
            @Override
            public EntityManagerFactory getInstance() {
                return PersistenceUnits.getInstance().factory(persistenceUnit);
            }

            @Override
            public void release() {
                // closed by PersistenceUnits when the container shuts down
            }
        };
    }
}
