package de.hilling.junit.cdi.jpa.internal;

import jakarta.enterprise.inject.spi.InjectionPoint;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.PersistenceContextType;
import jakarta.persistence.PersistenceUnit;
import jakarta.persistence.SynchronizationType;

import java.lang.reflect.Field;
import java.lang.reflect.Member;
import java.lang.reflect.Method;

import org.jboss.weld.injection.spi.JpaInjectionServices;
import org.jboss.weld.injection.spi.ResourceReferenceFactory;
import org.jboss.weld.injection.spi.helpers.SimpleResourceReference;

import de.hilling.junit.cdi.CdiTestException;

/**
 * Gives Weld the {@link EntityManager} for {@code @PersistenceContext} and the {@link EntityManagerFactory} for
 * {@code @PersistenceUnit} injection points.
 * <p>
 * Only transaction-scoped, synchronized persistence contexts without properties are supported. An injection point with
 * {@code type = EXTENDED}, {@code synchronization = UNSYNCHRONIZED} or {@code properties} is refused with a
 * {@link CdiTestException} when it is injected, not when Weld registers it: Weld registers every injection point while
 * the container boots, and a failure there would stop the container for all tests.
 * </p>
 */
public class TestJpaInjectionServices implements JpaInjectionServices {
    /**
     * The unit of an injection point without {@code unitName}. An application server takes the only unit of the
     * application instead; cdi-test always takes the unit with this name, so give {@code unitName} if your unit has
     * another name.
     */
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
        String unsupported = unsupportedOption(injectionPoint, persistenceContext);
        if (unsupported != null) {
            // reported when the injection point is injected, so only the tests that use it fail
            return () -> {
                throw new CdiTestException(unsupported);
            };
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

    /**
     * @return the message for an option of {@code @PersistenceContext} that cdi-test does not support, or {@code null}.
     */
    private static String unsupportedOption(InjectionPoint injectionPoint, PersistenceContext persistenceContext) {
        String where = describe(injectionPoint);
        if (persistenceContext.type() == PersistenceContextType.EXTENDED) {
            return where + " is annotated with @PersistenceContext(type = EXTENDED), but cdi-test supports only"
                   + " transaction-scoped persistence contexts. Remove type = EXTENDED: the injected EntityManager then"
                   + " belongs to the JTA transaction, or, without one, to the thread until the test ends. Or inject the"
                   + " EntityManagerFactory with @PersistenceUnit, create the EntityManager yourself and close it.";
        }
        if (persistenceContext.synchronization() == SynchronizationType.UNSYNCHRONIZED) {
            return where + " is annotated with @PersistenceContext(synchronization = UNSYNCHRONIZED), but cdi-test"
                   + " supports only synchronized persistence contexts, which join the JTA transaction. Remove"
                   + " synchronization = UNSYNCHRONIZED. Or inject the EntityManagerFactory with @PersistenceUnit, create"
                   + " the EntityManager yourself with createEntityManager(SynchronizationType.UNSYNCHRONIZED) and close"
                   + " it.";
        }
        if (persistenceContext.properties().length > 0) {
            return where + " is annotated with @PersistenceContext(properties = ...), but cdi-test does not pass"
                   + " properties on: all injection points of a unit share the EntityManager of the transaction."
                   + " Remove the properties and set them for the unit in persistence.xml, or on the EntityManager"
                   + " with setProperty().";
        }
        return null;
    }

    private static String describe(InjectionPoint injectionPoint) {
        Member member = injectionPoint.getMember();
        if (member == null) {
            return "Injection point " + injectionPoint;
        }
        String kind = member instanceof Field ? "Field" : member instanceof Method ? "Method" : "Member";
        return kind + " " + member.getName() + " of class " + member.getDeclaringClass().getName();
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
