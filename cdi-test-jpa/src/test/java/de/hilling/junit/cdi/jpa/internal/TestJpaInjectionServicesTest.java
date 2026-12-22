package de.hilling.junit.cdi.jpa.internal;

import jakarta.enterprise.inject.Vetoed;
import jakarta.enterprise.inject.spi.Annotated;
import jakarta.enterprise.inject.spi.InjectionPoint;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.PersistenceContextType;
import jakarta.persistence.PersistenceProperty;
import jakarta.persistence.SynchronizationType;

import java.lang.reflect.Field;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import org.jboss.weld.injection.spi.ResourceReferenceFactory;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import de.hilling.junit.cdi.CdiTestException;

/**
 * {@code @PersistenceContext} options that cdi-test does not support are refused with a message that names the
 * injection point and says what to do.
 * <p>
 * Weld registers every injection point while the container boots, so the registration itself must not fail: it
 * would stop the container, and every test of the run would fail. The mistake is reported when the injection point
 * is injected, so only the tests that use it fail. The injection points are stubbed here; {@code
 * UnsupportedPersistenceContextTest} shows the same in a running container.
 * </p>
 */
@DisplayName("Registering a @PersistenceContext injection point")
class TestJpaInjectionServicesTest {

    private final TestJpaInjectionServices services = new TestJpaInjectionServices();

    @Test
    @DisplayName("without options gives the transaction-scoped EntityManager of the unit cdi-test")
    void defaultUnit() {
        EntityManager entityManager = services.registerPersistenceContextInjectionPoint(injectionPoint("plain"))
                                              .createResource()
                                              .getInstance();
        assertEquals("EntityManager of persistence unit " + TestJpaInjectionServices.DEFAULT_TEST_PERSISTENCE_UNIT,
                     entityManager.toString());
    }

    @Test
    @DisplayName("with type EXTENDED is refused when it is injected")
    void extended() {
        CdiTestException thrown = refused("extended");
        assertTrue(thrown.getMessage().contains("type = EXTENDED"), thrown.getMessage());
        assertTrue(thrown.getMessage().contains("only transaction-scoped persistence contexts"), thrown.getMessage());
    }

    @Test
    @DisplayName("with synchronization UNSYNCHRONIZED is refused when it is injected")
    void unsynchronized() {
        CdiTestException thrown = refused("unsynchronized");
        assertTrue(thrown.getMessage().contains("synchronization = UNSYNCHRONIZED"), thrown.getMessage());
        assertTrue(thrown.getMessage().contains("only synchronized persistence contexts"), thrown.getMessage());
    }

    @Test
    @DisplayName("with properties is refused when it is injected")
    void withProperties() {
        CdiTestException thrown = refused("withProperties");
        assertTrue(thrown.getMessage().contains("properties"), thrown.getMessage());
        assertTrue(thrown.getMessage().contains("persistence.xml"), thrown.getMessage());
    }

    @Test
    @DisplayName("that is refused does not make its unit one that is cleaned")
    void refusedUnitIsNotRegistered() {
        refused("extended");
        assertFalse(PersistenceUnits.getInstance().unitNames().contains(Holder.REFUSED_UNIT),
                    "the unit of a refused injection point must not be cleaned");
    }

    /**
     * Registers the injection point, which must work, and injects it, which must fail.
     */
    private CdiTestException refused(String fieldName) {
        ResourceReferenceFactory<EntityManager> factory =
                services.registerPersistenceContextInjectionPoint(injectionPoint(fieldName));
        CdiTestException thrown = assertThrows(CdiTestException.class, factory::createResource);
        assertTrue(thrown.getMessage().contains("Field " + fieldName + " of class " + Holder.class.getName()),
                   thrown.getMessage());
        return thrown;
    }

    private static InjectionPoint injectionPoint(String fieldName) {
        Field field;
        try {
            field = Holder.class.getDeclaredField(fieldName);
        } catch (NoSuchFieldException e) {
            throw new IllegalArgumentException(e);
        }
        Annotated annotated = mock(Annotated.class);
        when(annotated.getAnnotation(PersistenceContext.class)).thenReturn(field.getAnnotation(PersistenceContext.class));
        InjectionPoint injectionPoint = mock(InjectionPoint.class);
        when(injectionPoint.getAnnotated()).thenReturn(annotated);
        when(injectionPoint.getMember()).thenReturn(field);
        return injectionPoint;
    }

    /**
     * Not a bean: the container must not register its injection points.
     */
    @Vetoed
    @SuppressWarnings("unused")
    private static class Holder {
        static final String REFUSED_UNIT = "refused-unit";

        @PersistenceContext
        private EntityManager plain;

        @PersistenceContext(unitName = REFUSED_UNIT, type = PersistenceContextType.EXTENDED)
        private EntityManager extended;

        @PersistenceContext(unitName = REFUSED_UNIT, synchronization = SynchronizationType.UNSYNCHRONIZED)
        private EntityManager unsynchronized;

        @PersistenceContext(unitName = REFUSED_UNIT,
                            properties = @PersistenceProperty(name = "jakarta.persistence.lock.timeout", value = "1000"))
        private EntityManager withProperties;
    }
}
