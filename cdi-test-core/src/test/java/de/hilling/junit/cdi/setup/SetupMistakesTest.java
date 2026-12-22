package de.hilling.junit.cdi.setup;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.platform.engine.discovery.DiscoverySelectors.selectClass;
import static org.mockito.Mockito.RETURNS_DEEP_STUBS;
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
import java.util.stream.Stream;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.platform.engine.TestExecutionResult;
import org.junit.platform.testkit.engine.EngineExecutionResults;
import org.junit.platform.testkit.engine.EngineTestKit;
import org.junit.platform.testkit.engine.Event;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import de.hilling.junit.cdi.CdiTestException;
import de.hilling.junit.cdi.CdiTestJunitExtension;
import de.hilling.junit.cdi.InvocationTargetManager;
import de.hilling.junit.cdi.beans.ConstructorInjected;
import de.hilling.junit.cdi.beans.Person;
import de.hilling.junit.cdi.service.BackendService;
import de.hilling.junit.cdi.service.BackendServiceTestImplementation;
import de.hilling.junit.cdi.service.OverriddenService;
import de.hilling.junit.cdi.service.OverridingServiceImpl;
import de.hilling.junit.cdi.service.SampleService;
import de.hilling.junit.cdi.service.TestQualifier;

/**
 * Mistakes in the set-up of a test that would otherwise go unnoticed are reported with a {@link CdiTestException}
 * (issue #218). Each nested class is a test with one such mistake; it is run with the JUnit test kit, not by the build
 * itself. The classes at the end show set-ups that are fine and must not be reported.
 * <p>
 * Only mocks that the test declares are checked: mocks in fields of the test instances, and mocks given to
 * {@link InvocationTargetManager#addMock(Class, Object)}. A mock of an interface or a superclass replaces the bean
 * behind it if exactly one bean fits. Other mocks, for example in a local variable, are values and never reported.
 * </p>
 */
class SetupMistakesTest {

    // --- mocks that cannot take effect

    @Test
    void mockOfAnInterfaceWithSeveralBeansIsReported() {
        assertReported(MockOfAnInterfaceWithSeveralBeans.class, Channel.class.getName(), MailChannel.class.getName(),
                       SmsChannel.class.getName(), "several");
    }

    @Test
    void mockOfAnInterfaceWhoseBeanCannotBeRedirectedIsReported() {
        assertReported(MockOfAnInterfaceWhoseBeanCannotBeRedirected.class, FinalBean.class.getName(), "final");
    }

    @Test
    void mockOfAFinalBeanIsReported() {
        assertReported(MockOfAFinalBean.class, FinalBean.class.getName(), "final");
    }

    @Test
    void mockOfAProducedBeanIsReported() {
        assertReported(MockOfAProducedBean.class, ProducedGreeting.class.getName(), "producer");
    }

    @Test
    void mockOfABeanWithActiveTestImplementationIsReported() {
        assertReported(MockOfABeanWithActiveTestImplementation.class, BackendService.class.getName(),
                       BackendServiceTestImplementation.class.getName());
    }

    @Test
    void addMockOfAFinalBeanIsReported() {
        assertReported(AddMockOfAFinalBean.class, FinalBean.class.getName(), "final");
    }

    @Test
    void addMockOfAnInterfaceWithSeveralBeansIsReported() {
        assertReported(AddMockOfAnInterfaceWithSeveralBeans.class, Channel.class.getName(), "several");
    }

    @Test
    void addMockOfATypeWithoutBeanIsReported() {
        assertReported(AddMockOfATypeWithoutBean.class, NoBean.class.getName(), "no bean");
    }

    // --- mocks that replace a bean

    @Test
    void mockOfAnInterfaceReplacesTheBeanBehindIt() {
        assertPasses(MockOfAnInterface.class);
    }

    @Test
    void mockOfAnInterfaceWithAQualifierReplacesTheQualifiedBean() {
        assertPasses(MockOfAnInterfaceWithAQualifier.class);
    }

    @Test
    void mockOfABeanWithoutPublicConstructorReplacesIt() {
        assertPasses(MockOfABeanWithoutPublicConstructor.class);
    }

    @Test
    void mockOfABeanWithAnInjectConstructorReplacesIt() {
        assertPasses(MockOfABeanWithAnInjectConstructor.class);
    }

    @Test
    void mockOfANestedBeanReplacesIt() {
        assertPasses(MockOfANestedBean.class);
    }

    @Test
    void mockCreatedInAFieldInitializerReplacesTheBean() {
        assertPasses(MockCreatedInAFieldInitializer.class);
    }

    @Test
    void mockitoExtensionBeforeCdiTestExtensionIsFine() {
        assertPasses(MockitoExtensionFirst.class);
    }

    @Test
    void addMockOfAnInterfaceReplacesTheBeanBehindIt() {
        assertPasses(AddMockOfAnInterface.class);
    }

    @Test
    void addMockOfANestedBeanReplacesIt() {
        assertPasses(AddMockOfANestedBean.class);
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
    void interfaceMockAsAValueIsFine() {
        assertPasses(InterfaceMockAsAValue.class);
    }

    @Test
    void deepStubsAreFine() {
        assertPasses(DeepStubs.class);
    }

    @Test
    void valueMockFromAMethodSourceIsFine() {
        assertPasses(ValueMockFromAMethodSource.class);
    }

    @Test
    void valueMockInAStaticConstantIsFine() {
        assertPasses(ValueMockInAStaticConstant.class);
    }

    @Test
    void localMockOfABeanThatCannotBeRedirectedIsFine() {
        assertPasses(LocalMockOfABeanThatCannotBeRedirected.class);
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
    static class MockOfAnInterfaceWithSeveralBeans {
        @Mock
        private Channel channel;

        @Test
        void test() {
        }
    }

    @ExtendWith(CdiTestJunitExtension.class)
    @ExtendWith(MockitoExtension.class)
    static class MockOfAnInterfaceWhoseBeanCannotBeRedirected {
        @Mock
        private Labelled labelled;
        @Inject
        private Consumer consumer;

        @Test
        void test() {
            consumer.finalBean();
        }
    }

    @ExtendWith(CdiTestJunitExtension.class)
    @ExtendWith(MockitoExtension.class)
    static class MockOfAFinalBean {
        @Mock
        private FinalBean finalBean;
        @Inject
        private Consumer consumer;

        @Test
        void test() {
            consumer.finalBean();
        }
    }

    @ExtendWith(CdiTestJunitExtension.class)
    @ExtendWith(MockitoExtension.class)
    static class MockOfAProducedBean {
        @Mock
        private ProducedGreeting greetingMock;
        @Inject
        private ProducedGreeting greeting;

        @Test
        void test() {
            greeting.text();
        }
    }

    @ExtendWith(CdiTestJunitExtension.class)
    @ExtendWith(MockitoExtension.class)
    static class MockOfABeanWithActiveTestImplementation {
        @Mock
        private BackendService backendService;
        @Inject
        private BackendServiceTestImplementation testImplementation;
        @Inject
        private SampleService sampleService;

        @Test
        void test() {
            sampleService.storePerson(new Person());
        }
    }

    @ExtendWith(CdiTestJunitExtension.class)
    static class AddMockOfAFinalBean {
        @Inject
        private InvocationTargetManager invocationTargetManager;

        @Test
        void test() {
            invocationTargetManager.addMock(FinalBean.class, mock(FinalBean.class));
        }
    }

    @ExtendWith(CdiTestJunitExtension.class)
    static class AddMockOfAnInterfaceWithSeveralBeans {
        @Inject
        private InvocationTargetManager invocationTargetManager;

        @Test
        void test() {
            invocationTargetManager.addMock(Channel.class, text -> "fake");
        }
    }

    /**
     * A type that no bean has.
     */
    interface NoBean {
        String name();
    }

    @ExtendWith(CdiTestJunitExtension.class)
    static class AddMockOfATypeWithoutBean {
        @Inject
        private InvocationTargetManager invocationTargetManager;

        @Test
        void test() {
            invocationTargetManager.addMock(NoBean.class, () -> "fake");
        }
    }

    @ExtendWith(CdiTestJunitExtension.class)
    @ExtendWith(MockitoExtension.class)
    static class MockOfAnInterface {
        @Inject
        private BackendService backendService;
        @Mock
        private OverriddenService overriddenService;

        @Test
        void test() {
            when(overriddenService.serviceMethod()).thenReturn("mock");
            assertEquals("mock", backendService.storePerson(new Person()));
            assertEquals("QualifiedOverriddenServiceImpl", backendService.storePersonQualified(new Person()));
        }
    }

    @ExtendWith(CdiTestJunitExtension.class)
    @ExtendWith(MockitoExtension.class)
    static class MockOfAnInterfaceWithAQualifier {
        @Inject
        private BackendService backendService;
        @Mock
        @TestQualifier
        private OverriddenService overriddenService;

        @Test
        void test() {
            when(overriddenService.serviceMethod()).thenReturn("mock");
            assertEquals("mock", backendService.storePersonQualified(new Person()));
            assertEquals("OverridingServiceImpl", backendService.storePerson(new Person()));
        }
    }

    @ExtendWith(CdiTestJunitExtension.class)
    @ExtendWith(MockitoExtension.class)
    static class MockOfABeanWithoutPublicConstructor {
        @Mock
        private NoPublicConstructorBean noPublicConstructorBean;
        @Inject
        private Consumer consumer;

        @Test
        void test() {
            when(noPublicConstructorBean.name()).thenReturn("mock");
            assertEquals("mock", consumer.noPublicConstructorBean());
        }
    }

    @ExtendWith(CdiTestJunitExtension.class)
    @ExtendWith(MockitoExtension.class)
    static class MockOfABeanWithAnInjectConstructor {
        @Mock
        private ConstructorInjected constructorInjectedMock;
        @Inject
        private ConstructorInjected constructorInjected;

        @Test
        void test() {
            assertNull(constructorInjected.getPerson());
        }
    }

    @ExtendWith(CdiTestJunitExtension.class)
    @ExtendWith(MockitoExtension.class)
    static class MockOfANestedBean {
        @Mock
        private BeanHolder.NestedBean nestedBean;
        @Inject
        private Consumer consumer;

        @Test
        void test() {
            when(nestedBean.name()).thenReturn("mock");
            assertEquals("mock", consumer.nestedBean());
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
    static class AddMockOfAnInterface {
        @Inject
        private BackendService backendService;
        @Inject
        private InvocationTargetManager invocationTargetManager;

        @Test
        void test() {
            invocationTargetManager.addMock(OverriddenService.class, () -> "fake");
            assertEquals("fake", backendService.storePerson(new Person()));
        }
    }

    @ExtendWith(CdiTestJunitExtension.class)
    static class AddMockOfANestedBean {
        @Inject
        private Consumer consumer;
        @Inject
        private InvocationTargetManager invocationTargetManager;

        @Test
        void test() {
            invocationTargetManager.addMock(BeanHolder.NestedBean.class, new BeanHolder.NestedBean() {
                @Override
                public String name() {
                    return "fake";
                }
            });
            assertEquals("fake", consumer.nestedBean());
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

    /**
     * A plain class, no bean, that gets its collaborator by hand.
     */
    static class Greeter {
        private final OverriddenService service;

        Greeter(OverriddenService service) {
            this.service = service;
        }

        String greet() {
            return "hello " + service.serviceMethod();
        }
    }

    /**
     * A plain interface, no bean, whose method returns a type that a bean injects.
     */
    interface ServiceDirectory {
        OverriddenService overriddenService();
    }

    @ExtendWith(CdiTestJunitExtension.class)
    static class InterfaceMockAsAValue {
        @Inject
        private BackendService backendService;

        @Test
        void test() {
            OverriddenService value = mock(OverriddenService.class);
            when(value.serviceMethod()).thenReturn("value");
            assertEquals("hello value", new Greeter(value).greet());
            assertEquals("OverridingServiceImpl", backendService.storePerson(new Person()));
        }
    }

    @ExtendWith(CdiTestJunitExtension.class)
    static class DeepStubs {
        @Inject
        private BackendService backendService;

        @Test
        void test() {
            ServiceDirectory directory = mock(ServiceDirectory.class, RETURNS_DEEP_STUBS);
            when(directory.overriddenService().serviceMethod()).thenReturn("deep");
            assertEquals("deep", directory.overriddenService().serviceMethod());
            assertEquals("OverridingServiceImpl", backendService.storePerson(new Person()));
        }
    }

    @ExtendWith(CdiTestJunitExtension.class)
    static class ValueMockFromAMethodSource {
        @Inject
        private BackendService backendService;

        static Stream<OverriddenService> services() {
            OverriddenService service = mock(OverriddenService.class);
            when(service.serviceMethod()).thenReturn("value");
            return Stream.of(service);
        }

        @ParameterizedTest
        @MethodSource("services")
        void test(OverriddenService service) {
            assertEquals("hello value", new Greeter(service).greet());
            assertEquals("OverridingServiceImpl", backendService.storePerson(new Person()));
        }
    }

    @ExtendWith(CdiTestJunitExtension.class)
    static class ValueMockInAStaticConstant {
        private static final OverriddenService VALUE = mock(OverriddenService.class);
        @Inject
        private BackendService backendService;

        @Test
        void test() {
            when(VALUE.serviceMethod()).thenReturn("value");
            assertEquals("hello value", new Greeter(VALUE).greet());
            assertEquals("OverridingServiceImpl", backendService.storePerson(new Person()));
        }
    }

    @ExtendWith(CdiTestJunitExtension.class)
    static class LocalMockOfABeanThatCannotBeRedirected {
        @Inject
        private Consumer consumer;

        @Test
        void test() {
            FinalBean value = mock(FinalBean.class);
            when(value.name()).thenReturn("value");
            assertEquals("value", value.name());
            assertEquals("real", consumer.finalBean());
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
