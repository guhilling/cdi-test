package de.hilling.junit.cdi.setup;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.platform.engine.discovery.DiscoverySelectors.selectClass;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import jakarta.annotation.Resource;
import jakarta.inject.Inject;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.platform.engine.TestExecutionResult;
import org.junit.platform.testkit.engine.EngineExecutionResults;
import org.junit.platform.testkit.engine.EngineTestKit;
import org.junit.platform.testkit.engine.Event;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import de.hilling.junit.cdi.CdiTestException;
import de.hilling.junit.cdi.CdiTestJunitExtension;
import de.hilling.junit.cdi.beans.Person;
import de.hilling.junit.cdi.service.BackendService;
import de.hilling.junit.cdi.service.BackendServiceTestImplementation;
import de.hilling.junit.cdi.service.OverriddenService;
import de.hilling.junit.cdi.service.OverridingServiceImpl;
import de.hilling.junit.cdi.service.SampleService;

/**
 * Mistakes in the set-up of a test that would otherwise go unnoticed are reported with a {@link CdiTestException}
 * (issue #218). Each nested class is a test with one such mistake; it is run with the JUnit test kit, not by the build
 * itself. The classes at the end show set-ups that are fine and must not be reported.
 */
class SetupMistakesTest {

    // --- mocks that cannot take effect

    @Test
    void mockOfAnInterfaceIsReported() {
        assertReported(MockOfAnInterface.class, OverriddenService.class.getName(), OverridingServiceImpl.class.getName());
    }

    @Test
    void mockOfAFinalBeanIsReported() {
        assertReported(MockOfAFinalBean.class, FinalBean.class.getName(), "final");
    }

    @Test
    void mockOfABeanWithoutPublicConstructorIsReported() {
        assertReported(MockOfABeanWithoutPublicConstructor.class, NoPublicConstructorBean.class.getName(), "constructor");
    }

    @Test
    void mockOfANestedBeanIsReported() {
        assertReported(MockOfANestedBean.class, BeanHolder.NestedBean.class.getName(), "nested");
    }

    @Test
    void mockCreatedInAFieldInitializerIsReported() {
        assertReported(MockCreatedInAFieldInitializer.class, BackendService.class.getName(), "before the test started");
    }

    @Test
    void mockitoExtensionBeforeCdiTestExtensionIsReported() {
        assertReported(MockitoExtensionFirst.class, BackendService.class.getName(), "MockitoExtension");
    }

    @Test
    void mockOfABeanWithActiveTestImplementationIsReported() {
        assertReported(MockOfABeanWithActiveTestImplementation.class, BackendService.class.getName(),
                       BackendServiceTestImplementation.class.getName());
    }

    // --- test implementations that cannot take effect

    @Test
    void testImplementationWithoutClassToReplaceIsReported() {
        assertReported(TestImplementationWithoutClassToReplace.class, InterfaceOnlyTestImplementation.class.getName(),
                       "value");
    }

    @Test
    void testImplementationOfAnInterfaceIsReported() {
        assertReported(TestImplementationOfAnInterface.class, InterfaceTestImplementation.class.getName(), "interface");
    }

    @Test
    void twoTestImplementationsOfOneBeanAreReported() {
        assertReported(TwoTestImplementationsOfOneBean.class, BackendServiceTestImplementation.class.getName(),
                       SecondBackendServiceTestImplementation.class.getName());
    }

    // --- the test class

    @Test
    void postConstructOnTheTestClassIsReported() {
        assertReported(PostConstructOnTheTestClass.class, "@PostConstruct", "@BeforeEach");
    }

    @Test
    void preDestroyOnTheTestClassIsReported() {
        assertReported(PreDestroyOnTheTestClass.class, "@PreDestroy", "@AfterEach");
    }

    @Test
    void staticInjectFieldIsReported() {
        assertReported(StaticInjectField.class, "static", "sampleService");
    }

    @Test
    void staticInjectMethodIsReported() {
        assertReported(StaticInjectMethod.class, "static", "initialize");
    }

    @Test
    void replacedAnnotationThatIsNotInjectedIsReported() {
        assertReported(ResourceInAClassWithoutPublicConstructor.class, "@" + Resource.class.getName(), "@Inject");
    }

    @Test
    void replacedAnnotationInANestedClassIsReported() {
        assertReported(ResourceInANestedClass.class, "@" + Resource.class.getName(), "@Nested");
    }

    @Test
    void testsAtTheSameTimeAreReported() {
        EngineExecutionResults results = EngineTestKit.engine("junit-jupiter")
                                                      .configurationParameters(Map.of(
                                                              "junit.jupiter.execution.parallel.enabled", "true",
                                                              "junit.jupiter.execution.parallel.mode.default", "concurrent",
                                                              "junit.jupiter.execution.parallel.config.strategy", "fixed",
                                                              "junit.jupiter.execution.parallel.config.fixed.parallelism", "2"))
                                                      .selectors(selectClass(TwoTestsAtTheSameTime.class))
                                                      .execute();
        List<Throwable> failures = failures(results);
        assertFalse(failures.isEmpty(), "two tests ran at the same time without a message");
        assertMessage(failures.get(0), "at the same time");
    }

    // --- set-ups that are fine

    @Test
    void mocksOfPlainCollaboratorsAreFine() {
        assertPasses(MocksOfPlainCollaborators.class);
    }

    @Test
    void mockCreatedByAProducerIsFine() {
        assertPasses(MockCreatedByAProducer.class);
    }

    @Test
    void mockOfAGlobalTestImplementationIsFine() {
        assertPasses(MockOfAGlobalTestImplementation.class);
    }

    @Test
    void mockCreatedInBeforeEachIsFine() {
        assertPasses(MockCreatedInBeforeEach.class);
    }

    @Test
    void mockInATestWithOneInstancePerClassIsFine() {
        assertPasses(MockInATestWithOneInstancePerClass.class);
    }

    @Test
    void postConstructThatIsAlsoBeforeEachIsFine() {
        assertPasses(PostConstructThatIsAlsoBeforeEach.class);
    }

    @Test
    void replacedAnnotationInAPublicClassIsFine() {
        assertPasses(ResourceInAPublicClass.class);
    }

    // --- helpers

    private static void assertReported(Class<?> testClass, String... messageParts) {
        List<Throwable> failures = failures(run(testClass));
        assertEquals(1, failures.size(), "failures of " + testClass.getSimpleName() + ": " + failures);
        assertMessage(failures.get(0), messageParts);
    }

    private static void assertMessage(Throwable failure, String... messageParts) {
        CdiTestException exception = cdiTestException(failure);
        assertNotNull(exception, () -> "expected a CdiTestException, got " + failure);
        for (String part : messageParts) {
            assertTrue(exception.getMessage().contains(part), () -> "'" + part + "' missing in: " + exception.getMessage());
        }
    }

    private static void assertPasses(Class<?> testClass) {
        EngineExecutionResults results = run(testClass);
        assertEquals(List.of(), failures(results));
        assertTrue(results.testEvents().succeeded().count() > 0, "no test of " + testClass.getSimpleName() + " ran");
    }

    private static EngineExecutionResults run(Class<?> testClass) {
        return EngineTestKit.engine("junit-jupiter").selectors(selectClass(testClass)).execute();
    }

    private static List<Throwable> failures(EngineExecutionResults results) {
        List<Throwable> failures = new ArrayList<>();
        results.allEvents()
               .failed()
               .stream()
               .map(Event::getPayload)
               .forEach(payload -> payload.map(TestExecutionResult.class::cast)
                                          .flatMap(TestExecutionResult::getThrowable)
                                          .ifPresent(failures::add));
        return failures;
    }

    private static CdiTestException cdiTestException(Throwable failure) {
        for (Throwable cause = failure; cause != null; cause = cause.getCause()) {
            if (cause instanceof CdiTestException) {
                return (CdiTestException) cause;
            }
        }
        return null;
    }

    // --- the tests with a mistake

    @ExtendWith(CdiTestJunitExtension.class)
    @ExtendWith(MockitoExtension.class)
    static class MockOfAnInterface {
        @Inject
        private BackendService backendService;
        @Mock
        private OverriddenService overriddenService;

        @Test
        void test() {
            backendService.storePerson(new Person());
        }
    }

    @ExtendWith(CdiTestJunitExtension.class)
    static class MockOfAFinalBean {
        @Inject
        private Consumer consumer;

        @Test
        void test() {
            mock(FinalBean.class);
            consumer.finalBean();
        }
    }

    @ExtendWith(CdiTestJunitExtension.class)
    static class MockOfABeanWithoutPublicConstructor {
        @Inject
        private Consumer consumer;

        @Test
        void test() {
            mock(NoPublicConstructorBean.class);
            consumer.noPublicConstructorBean();
        }
    }

    @ExtendWith(CdiTestJunitExtension.class)
    static class MockOfANestedBean {
        @Inject
        private Consumer consumer;

        @Test
        void test() {
            mock(BeanHolder.NestedBean.class);
            consumer.nestedBean();
        }
    }

    @ExtendWith(CdiTestJunitExtension.class)
    static class MockCreatedInAFieldInitializer {
        private final BackendService backendService = mock(BackendService.class);
        @Inject
        private SampleService sampleService;

        @Test
        void test() {
            Person person = new Person();
            sampleService.storePerson(person);
            verify(backendService).storePerson(person);
        }
    }

    @ExtendWith(MockitoExtension.class)
    @ExtendWith(CdiTestJunitExtension.class)
    static class MockitoExtensionFirst {
        @Mock
        private BackendService backendService;
        @Inject
        private SampleService sampleService;

        @Test
        void test() {
            Person person = new Person();
            sampleService.storePerson(person);
            verify(backendService).storePerson(person);
        }
    }

    @ExtendWith(CdiTestJunitExtension.class)
    static class MockOfABeanWithActiveTestImplementation {
        @Inject
        private BackendServiceTestImplementation testImplementation;
        @Inject
        private SampleService sampleService;

        @Test
        void test() {
            mock(BackendService.class);
            sampleService.storePerson(new Person());
        }
    }

    @ExtendWith(CdiTestJunitExtension.class)
    static class TestImplementationWithoutClassToReplace {
        @Inject
        private InterfaceOnlyTestImplementation testImplementation;

        @Test
        void test() {
        }
    }

    @ExtendWith(CdiTestJunitExtension.class)
    static class TestImplementationOfAnInterface {
        @Inject
        private InterfaceTestImplementation testImplementation;

        @Test
        void test() {
        }
    }

    @ExtendWith(CdiTestJunitExtension.class)
    static class TwoTestImplementationsOfOneBean {
        @Inject
        private BackendServiceTestImplementation first;
        @Inject
        private SecondBackendServiceTestImplementation second;

        @Test
        void test() {
        }
    }

    @ExtendWith(CdiTestJunitExtension.class)
    static class PostConstructOnTheTestClass {
        @PostConstruct
        void setUp() {
        }

        @Test
        void test() {
        }
    }

    @ExtendWith(CdiTestJunitExtension.class)
    static class PreDestroyOnTheTestClass {
        @PreDestroy
        void tearDown() {
        }

        @Test
        void test() {
        }
    }

    @ExtendWith(CdiTestJunitExtension.class)
    static class StaticInjectField {
        @Inject
        private static SampleService sampleService;

        @Test
        void test() {
        }
    }

    @ExtendWith(CdiTestJunitExtension.class)
    static class StaticInjectMethod {
        @Inject
        static void initialize(SampleService sampleService) {
        }

        @Test
        void test() {
        }
    }

    /**
     * Not public, so its implicit constructor is not public either.
     */
    @ExtendWith(CdiTestJunitExtension.class)
    static class ResourceInAClassWithoutPublicConstructor {
        @Resource
        private SampleService sampleService;

        @Test
        void test() {
        }
    }

    @ExtendWith(CdiTestJunitExtension.class)
    public static class ResourceInANestedClass {
        @Nested
        class Inner {
            @Resource
            private SampleService sampleService;

            @Test
            void test() {
            }
        }
    }

    @ExtendWith(CdiTestJunitExtension.class)
    static class TwoTestsAtTheSameTime {
        @Test
        void first() throws InterruptedException {
            Thread.sleep(1000);
        }

        @Test
        void second() throws InterruptedException {
            Thread.sleep(1000);
        }
    }

    // --- tests without a mistake

    @ExtendWith(CdiTestJunitExtension.class)
    @ExtendWith(MockitoExtension.class)
    static class MocksOfPlainCollaborators {
        private final Runnable createdBeforeTheTest = mock(Runnable.class);
        @Mock
        private Runnable runnable;
        @Inject
        private Consumer consumer;
        @Inject
        private SampleService sampleService;

        @Test
        @SuppressWarnings("unchecked")
        void test() {
            UnusedFinalValue value = mock(UnusedFinalValue.class);
            Supplier<String> supplier = mock(Supplier.class);
            BackendService backendService = mock(BackendService.class);
            Person person = new Person();

            when(value.value()).thenReturn("mock");
            when(supplier.get()).thenReturn("mock");
            sampleService.storePerson(person);

            assertEquals("mock", value.value());
            assertEquals("mock", supplier.get());
            verify(backendService).storePerson(person);
            assertNotNull(createdBeforeTheTest);
            assertNotNull(runnable);
        }
    }

    @ExtendWith(CdiTestJunitExtension.class)
    @ExtendWith(MockitoExtension.class)
    static class MockCreatedByAProducer {
        @Inject
        private Consumer consumer;
        @Inject
        private BackendService backendService;

        @Test
        void test() {
            assertNull(consumer.producedMock());
        }
    }

    @ExtendWith(CdiTestJunitExtension.class)
    @ExtendWith(MockitoExtension.class)
    static class MockOfAGlobalTestImplementation {
        @Mock
        private OverridingServiceImpl overridingService;
        @Inject
        private BackendService backendService;

        @Test
        void test() {
            when(overridingService.serviceMethod()).thenReturn("mock");
            assertEquals("mock", backendService.storePerson(new Person()));
        }
    }

    @ExtendWith(CdiTestJunitExtension.class)
    static class MockCreatedInBeforeEach {
        private BackendService backendService;
        @Inject
        private SampleService sampleService;

        @BeforeEach
        void createMock() {
            backendService = mock(BackendService.class);
        }

        @Test
        void test() {
            Person person = new Person();
            sampleService.storePerson(person);
            verify(backendService).storePerson(person);
        }
    }

    @ExtendWith(CdiTestJunitExtension.class)
    @ExtendWith(MockitoExtension.class)
    @TestInstance(TestInstance.Lifecycle.PER_CLASS)
    static class MockInATestWithOneInstancePerClass {
        @Mock
        private BackendService backendService;
        @Inject
        private SampleService sampleService;

        @Test
        void first() {
            Person person = new Person();
            sampleService.storePerson(person);
            verify(backendService).storePerson(person);
        }

        @Test
        void second() {
            Person person = new Person();
            sampleService.storePerson(person);
            verify(backendService).storePerson(person);
        }
    }

    @ExtendWith(CdiTestJunitExtension.class)
    static class PostConstructThatIsAlsoBeforeEach {
        private boolean called;

        @PostConstruct
        @BeforeEach
        void setUp() {
            called = true;
        }

        @PreDestroy
        @AfterEach
        void tearDown() {
            called = false;
        }

        @Test
        void test() {
            assertTrue(called);
        }
    }

    @ExtendWith(CdiTestJunitExtension.class)
    public static class ResourceInAPublicClass {
        @Resource
        private SampleService sampleService;

        @Test
        void test() {
            assertNotNull(sampleService);
        }
    }
}
