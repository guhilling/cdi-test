package de.hilling.junit.cdi.jpa.internal;

import jakarta.enterprise.inject.spi.InjectionPoint;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.PersistenceUnit;

import org.jboss.weld.injection.spi.JpaInjectionServices;
import org.jboss.weld.injection.spi.ResourceReferenceFactory;
import org.jboss.weld.injection.spi.helpers.SimpleResourceReference;

import de.hilling.junit.cdi.CdiTestException;

public class TestJpaInjectionServices implements JpaInjectionServices {
    public static final String DEFAULT_TEST_PERSISTENCE_UNIT = "cdi-test";

    @Override
    // S2095: the proxy holds no resource and close() on it throws; TestEntityResources closes the EntityManagers
    // behind it.
    @SuppressWarnings("java:S2095")
    public ResourceReferenceFactory<EntityManager> registerPersistenceContextInjectionPoint(
    InjectionPoint injectionPoint) {
        PersistenceContext persistenceContext = injectionPoint.getAnnotated().getAnnotation(PersistenceContext.class);
        if(persistenceContext==null) {
            throw new CdiTestException("no @PersistenceContext annotation found on injection point " + injectionPoint);
        }
        String persistenceUnit = resolveUnitName(persistenceContext);
        PersistenceUnits.getInstance().register(persistenceUnit);
        // the same stateless proxy everywhere; the EntityManagers behind it are closed by TestEntityResources
        EntityManager entityManager = TransactionScopedEntityManager.create(persistenceUnit);
        return () -> new SimpleResourceReference<>(entityManager);
    }

    @Override
    public ResourceReferenceFactory<EntityManagerFactory> registerPersistenceUnitInjectionPoint(
    InjectionPoint injectionPoint) {
        PersistenceUnit persistenceUnit = injectionPoint.getAnnotated().getAnnotation(PersistenceUnit.class);
        if(persistenceUnit==null) {
            throw new CdiTestException("no @PersistenceUnit annotation found on injection point " + injectionPoint);
        }
        String unitName = resolveUnitName(persistenceUnit);
        PersistenceUnits.getInstance().register(unitName);
        // one factory per unit for the whole run; releasing the injection must not close it
        return () -> new SimpleResourceReference<>(PersistenceUnits.getInstance().factory(unitName));
    }

    private String resolveUnitName(PersistenceUnit persistenceUnit) {
        if(!persistenceUnit.unitName().isEmpty()) {
            return persistenceUnit.unitName();
        } else {
            return DEFAULT_TEST_PERSISTENCE_UNIT;
        }
    }

    private static String resolveUnitName(PersistenceContext persistenceContext) {
        if(!persistenceContext.unitName().isEmpty()) {
            return persistenceContext.unitName();
        } else {
            return DEFAULT_TEST_PERSISTENCE_UNIT;
        }
    }

    /**
     * Called by Weld when the container shuts down.
     */
    @Override
    public void cleanup() {
        PersistenceUnits.getInstance().closeAll();
    }
}
