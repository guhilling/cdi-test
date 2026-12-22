package de.hilling.junit.cdi.jpa;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Produces;
import jakarta.inject.Inject;
import jakarta.inject.Qualifier;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.PersistenceContextType;
import jakarta.persistence.PersistenceProperty;
import jakarta.persistence.SynchronizationType;

import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.util.Map;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.platform.engine.discovery.DiscoverySelectors.selectClass;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.platform.engine.TestExecutionResult;
import org.junit.platform.testkit.engine.EngineTestKit;

import de.hilling.junit.cdi.CdiTestException;
import de.hilling.junit.cdi.CdiTestJunitExtension;

/**
 * cdi-test injects only transaction-scoped, synchronized persistence contexts without properties. Other options of
 * {@code @PersistenceContext} fail the test that uses the injection point with a {@link CdiTestException}; the
 * container still starts, so the other tests of the run are not affected.
 * <p>
 * Each scenario is a test with one such injection point, in a test class, in a bean and in a producer field. They run
 * in their own JUnit run, so their outcome can be checked here.
 * </p>
 */
@DisplayName("An unsupported @PersistenceContext")
class UnsupportedPersistenceContextTest {

    private static Map<String, TestExecutionResult> results;

    @Test
    @DisplayName("with type EXTENDED in a test class fails the test")
    void extendedInTestClass() {
        String message = refused("extendedInTestClass()");
        assertTrue(message.contains("Field entityManager of class " + ExtendedInTestClass.class.getName()), message);
        assertTrue(message.contains("type = EXTENDED"), message);
        assertTrue(message.contains("only transaction-scoped persistence contexts"), message);
    }

    @Test
    @DisplayName("with synchronization UNSYNCHRONIZED in a bean fails the test that injects the bean")
    void unsynchronizedInBean() {
        String message = refused("unsynchronizedInBean()");
        assertTrue(message.contains("Field entityManager of class " + UnsynchronizedBean.class.getName()), message);
        assertTrue(message.contains("synchronization = UNSYNCHRONIZED"), message);
    }

    @Test
    @DisplayName("with properties in a producer field fails the test that injects the product")
    void propertiesInProducer() {
        String message = refused("propertiesInProducer()");
        assertTrue(message.contains("Field entityManager of class " + PropertiesProducer.class.getName()), message);
        assertTrue(message.contains("properties"), message);
    }

    @Test
    @DisplayName("does not affect the other tests of the run")
    void otherTestsRun() {
        TestExecutionResult result = runScenarios().get("supported()");
        assertNotNull(result, "the scenario with a supported injection point did not run");
        assertEquals(TestExecutionResult.Status.SUCCESSFUL, result.getStatus(),
                     () -> "a supported injection point failed: " + result.getThrowable()
                                                                        .map(Throwable::toString)
                                                                        .orElse(""));
    }

    private static String refused(String scenario) {
        TestExecutionResult result = runScenarios().get(scenario);
        assertNotNull(result, "scenario " + scenario + " did not run");
        assertEquals(TestExecutionResult.Status.FAILED, result.getStatus(),
                     "the unsupported injection point was not refused");
        Throwable thrown = result.getThrowable().orElseThrow();
        assertInstanceOf(CdiTestException.class, thrown, () -> "unexpected failure: " + thrown);
        return thrown.getMessage();
    }

    private static Map<String, TestExecutionResult> runScenarios() {
        if (results == null) {
            results = EngineTestKit.engine("junit-jupiter")
                                   .selectors(selectClass(ExtendedInTestClass.class),
                                              selectClass(UnsynchronizedInBean.class),
                                              selectClass(PropertiesInProducer.class),
                                              selectClass(Supported.class))
                                   .execute()
                                   .testEvents()
                                   .finished()
                                   .stream()
                                   .collect(Collectors.toMap(e -> e.getTestDescriptor().getDisplayName(),
                                                             e -> e.getRequiredPayload(TestExecutionResult.class)));
        }
        return results;
    }

    @Qualifier
    @Retention(RetentionPolicy.RUNTIME)
    @interface WithProperties {
    }

    public static class UnsynchronizedBean {
        @PersistenceContext(synchronization = SynchronizationType.UNSYNCHRONIZED)
        EntityManager entityManager;
    }

    @ApplicationScoped
    public static class PropertiesProducer {
        @Produces
        @WithProperties
        @PersistenceContext(properties = @PersistenceProperty(name = "jakarta.persistence.lock.timeout",
                                                              value = "1000"))
        EntityManager entityManager;
    }

    /*
     * The scenarios below are run only by the tests above (Surefire skips nested classes).
     */

    @ExtendWith(CdiTestJunitExtension.class)
    static class ExtendedInTestClass {
        @PersistenceContext(type = PersistenceContextType.EXTENDED)
        private EntityManager entityManager;

        @Test
        void extendedInTestClass() {
            entityManager.clear();
        }
    }

    @ExtendWith(CdiTestJunitExtension.class)
    static class UnsynchronizedInBean {
        @Inject
        private UnsynchronizedBean bean;

        @Test
        void unsynchronizedInBean() {
            bean.entityManager.clear();
        }
    }

    @ExtendWith(CdiTestJunitExtension.class)
    static class PropertiesInProducer {
        @Inject
        @WithProperties
        private EntityManager entityManager;

        @Test
        void propertiesInProducer() {
            entityManager.clear();
        }
    }

    @ExtendWith(CdiTestJunitExtension.class)
    static class Supported {
        @PersistenceContext
        private EntityManager entityManager;

        @Test
        void supported() {
            entityManager.clear();
        }
    }
}
