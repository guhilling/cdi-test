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
 * JUnit 5 extension for cdi lifecycle management and injection into test cases. Detailed documentation available at <a
 * href="https://cdi-test.hilling.de">Github Pages</a>
 * <p>
 * {@link Mockito} will be automatically added to the lifecycle so the {@link Mockito} JUnit Extension should <em>not</em> be added to the test
 * additionally.
 * </p>
 */
public class CdiTestJunitExtension implements TestInstancePostProcessor, BeforeAllCallback, AfterAllCallback, BeforeEachCallback, AfterEachCallback {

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
            Mockito.framework()
                    .addListener(invocationTargetManager)
                    .addListener(testSetupVerifier);
        }
        testSetupVerifier.clearMocksBeforeTest();
    }

    @Override
    public void afterAll(ExtensionContext context) {
        testSetupVerifier.clearMocksBeforeTest();
        if (--activeTestClasses == 0) {
            Mockito.framework()
                    .removeListener(invocationTargetManager)
                    .removeListener(testSetupVerifier);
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
        cleanUp.run(testSetupVerifier::testFinished);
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
