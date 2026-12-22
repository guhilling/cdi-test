package de.hilling.junit.cdi;

import jakarta.enterprise.context.spi.CreationalContext;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicReference;

import org.junit.jupiter.api.extension.AfterAllCallback;
import org.junit.jupiter.api.extension.AfterEachCallback;
import org.junit.jupiter.api.extension.BeforeAllCallback;
import org.junit.jupiter.api.extension.BeforeEachCallback;
import org.junit.jupiter.api.extension.BeforeTestExecutionCallback;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.junit.jupiter.api.extension.TestInstancePostProcessor;
import org.junit.platform.commons.support.HierarchyTraversalMode;
import org.junit.platform.commons.support.ReflectionSupport;
import org.mockito.Mockito;

import de.hilling.junit.cdi.annotations.ActivatableTestImplementation;
import de.hilling.junit.cdi.internal.lifecycle.LifecycleNotifier;
import de.hilling.junit.cdi.internal.scope.TestScopeExtension;
import de.hilling.junit.cdi.internal.scope.TestSetupVerifier;
import de.hilling.junit.cdi.internal.scope.context.TestContext;
import de.hilling.junit.cdi.internal.util.CleanUp;
import de.hilling.junit.cdi.scope.TestState;

/**
 * JUnit Jupiter extension for cdi lifecycle management and injection into test cases. Detailed documentation available
 * at <a href="https://cdi-test.hilling.de">Github Pages</a>
 * <p>
 * The extension finds the {@link Mockito} mocks created while a test runs by itself, so a mock created with
 * {@code Mockito.mock} in the test or in a {@code @BeforeEach} method needs no other extension. For {@code @Mock}
 * fields and parameters, also register Mockito's {@code MockitoExtension}, <em>after</em> this extension:
 * </p>
 * <pre>
 * &#64;ExtendWith(CdiTestJunitExtension.class)
 * &#64;ExtendWith(MockitoExtension.class)
 * class SomeTest {
 *     &#64;Mock
 *     private SomeBean someBean;
 * }
 * </pre>
 * <p>
 * The mocks in the fields of the test instances replace their beans right before the test method, after the
 * {@code @BeforeEach} methods, in either order of the two extensions. Registered after this extension, the
 * {@code MockitoExtension} creates the mocks while the test has started, so a mock of a bean's own class replaces the
 * bean in the {@code @BeforeEach} methods too.
 * </p>
 */
public class CdiTestJunitExtension implements TestInstancePostProcessor, BeforeAllCallback, AfterAllCallback, BeforeEachCallback,
                                              BeforeTestExecutionCallback, AfterEachCallback {

    /**
     * The unique id of the running test. cdi-test keeps the state of the running test in the container, which exists
     * once per JVM, so only one test can run at a time.
     */
    private static final AtomicReference<String> RUNNING_TEST = new AtomicReference<>();

    private final InvocationTargetManager invocationTargetManager;
    private final TestSetupVerifier       testSetupVerifier;
    private final ContextControlWrapper   contextControl = ContextControlWrapper.getInstance();

    private final LifecycleNotifier lifecycleNotifier;
    private       TestEnvironment   testEnvironment;
    private final List<CreationalContext<?>> testInstanceContexts = new ArrayList<>();
    private       int               activeTestClasses;

    public CdiTestJunitExtension() {
        invocationTargetManager = contextControl.getContextualReference(InvocationTargetManager.class);
        lifecycleNotifier = contextControl.getContextualReference(LifecycleNotifier.class);
        testSetupVerifier = contextControl.getContextualReference(TestSetupVerifier.class);
    }

    @Override
    public void beforeAll(ExtensionContext context) {
        // called again for every @Nested class; Mockito accepts a listener only once
        if (activeTestClasses++ == 0) {
            Mockito.framework().addListener(invocationTargetManager);
        }
    }

    @Override
    public void afterAll(ExtensionContext context) {
        if (--activeTestClasses == 0) {
            Mockito.framework().removeListener(invocationTargetManager);
        }
    }

    @Override
    public void postProcessTestInstance(Object testInstance, ExtensionContext context) {
        testEnvironment = contextControl.getContextualReference(TestEnvironment.class);
        testEnvironment.setTestInstance(testInstance);
    }

    @Override
    public void beforeEach(ExtensionContext context) {
        String running = RUNNING_TEST.compareAndExchange(null, context.getUniqueId());
        if (running != null) {
            throw new CdiTestException("Test " + context.getUniqueId() + " started while test " + running + " is still"
                                       + " running. cdi-test can run only one test at a time in a JVM, because all"
                                       + " tests share one container. Do not let JUnit run these tests at the same"
                                       + " time (junit.jupiter.execution.parallel.enabled); use several JVMs (forks)"
                                       + " instead.");
        }
        TestContext.activate();
        testEnvironment.setTestMethod(context.getRequiredTestMethod());
        testEnvironment.setTestName(context.getDisplayName());
        // for a @Nested class also the enclosing instances, outermost first
        List<Object> testInstances = context.getRequiredTestInstances().getAllInstances();
        List<Class<?>> testClasses = new ArrayList<>();
        for (Object instance : testInstances) {
            testClasses.add(instance.getClass());
        }
        lifecycleNotifier.notify(TestState.STARTING, context);
        contextControl.startContexts();
        testSetupVerifier.testStarting(testClasses);
        for (Object instance : testInstances) {
            testInstanceContexts.add(contextControl.inject(instance));
            testSetupVerifier.testInstanceInjected(instance);
        }
        Set<Class<?>> testImplementations = testImplementations(testInstances);
        testSetupVerifier.verifyTestImplementations(testImplementations);
        for (Class<?> testImplementation : testImplementations) {
            invocationTargetManager.activateAlternative(testImplementation);
        }
        lifecycleNotifier.notify(TestState.STARTED, context);
    }

    /**
     * Let the mocks in the fields of the test instances replace their beans. This runs after the {@code beforeEach}
     * of all extensions, so after the {@code MockitoExtension} created its mocks in any order, and after the
     * {@code @BeforeEach} methods.
     */
    @Override
    public void beforeTestExecution(ExtensionContext context) {
        for (Object instance : context.getRequiredTestInstances().getAllInstances()) {
            invocationTargetManager.addMocksInFields(instance);
        }
    }

    @Override
    public void afterEach(ExtensionContext context) {
        if (!context.getUniqueId().equals(RUNNING_TEST.get())) {
            // beforeEach refused to start this test, another one is running
            return;
        }
        // every step runs, also when one before it failed, so that the next test starts clean
        CleanUp cleanUp = new CleanUp();
        cleanUp.run(() -> lifecycleNotifier.notifyEach(TestState.FINISHING, context, cleanUp));
        for (int i = testInstanceContexts.size() - 1; i >= 0; i--) {
            cleanUp.run(testInstanceContexts.get(i)::release);
        }
        testInstanceContexts.clear();
        cleanUp.run(contextControl::stopContexts);
        cleanUp.run(() -> lifecycleNotifier.notifyEach(TestState.FINISHED, context, cleanUp));
        cleanUp.run(TestContext::deactivate);
        RUNNING_TEST.set(null);
        cleanUp.rethrow();
    }

    /**
     * The test implementations injected into the test instances. For a {@code @Nested} class these are also the ones
     * of the enclosing classes. If an enclosing class injects a test implementation of a class that an inner class
     * already replaces with another test implementation, the one of the inner class wins.
     *
     * @param testInstances the test instances, outermost first.
     * @return the test implementations to activate.
     */
    private Set<Class<?>> testImplementations(List<Object> testInstances) {
        TestScopeExtension extension = contextControl.getContextualReference(TestScopeExtension.class);
        Set<Class<?>> result = new LinkedHashSet<>();
        Set<Class<?>> replacedByInnerClasses = new HashSet<>();
        for (int i = testInstances.size() - 1; i >= 0; i--) {
            Set<Class<?>> replacedByThisClass = new HashSet<>();
            for (Field field : ReflectionSupport.findFields(testInstances.get(i).getClass(), this::isTestActivatable,
                                                            HierarchyTraversalMode.TOP_DOWN)) {
                Class<?> testImplementation = field.getType();
                ActivatableTestImplementation annotation = extension.annotationsFor(testImplementation);
                List<Class<?>> replaced = annotation == null ? List.of() : List.of(annotation.value());
                if (Collections.disjoint(replaced, replacedByInnerClasses)) {
                    result.add(testImplementation);
                    replacedByThisClass.addAll(replaced);
                }
            }
            replacedByInnerClasses.addAll(replacedByThisClass);
        }
        return result;
    }

    private boolean isTestActivatable(Field field) {
        Class<?> type = field.getType();
        return type.isAnnotationPresent(ActivatableTestImplementation.class);
    }

}
