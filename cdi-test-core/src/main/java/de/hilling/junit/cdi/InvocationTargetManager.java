package de.hilling.junit.cdi;

import jakarta.enterprise.event.Observes;
import jakarta.enterprise.inject.spi.BeanManager;
import jakarta.inject.Inject;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.extension.ExtensionContext;
import org.mockito.listeners.MockCreationListener;
import org.mockito.mock.MockCreationSettings;

import de.hilling.junit.cdi.annotations.ActivatableTestImplementation;
import de.hilling.junit.cdi.annotations.BypassTestInterceptor;
import de.hilling.junit.cdi.internal.scope.TestInformation;
import de.hilling.junit.cdi.internal.scope.TestScopeExtension;
import de.hilling.junit.cdi.lifecycle.TestEvent;
import de.hilling.junit.cdi.scope.TestState;
import de.hilling.junit.cdi.scope.TestSuiteScoped;

/**
 * Book keeping for mocks. Thread safe.
 * <p>
 * Mocks created by Mockito are registered automatically. A mock or fake created in another way, for example by another
 * mocking framework, can be registered with {@link #addMock(Class, Object)}. All mocks are forgotten when the test
 * finishes.
 * </p>
 */
@BypassTestInterceptor
@TestSuiteScoped
public class InvocationTargetManager implements MockCreationListener {

    private final BeanManager     beanManager;
    private final TestInformation testInformation;

    private final Map<Class<?>, Map<Class<?>, List<Object>>> activeMocksByTestClass    = new HashMap<>();
    private final Map<Class<?>, Set<Class<?>>>         activeAlternativesByTestClass = new HashMap<>();

    @Inject
    public InvocationTargetManager(BeanManager beanManager, TestInformation testInformation) {
        setUpEmptyElementsForNotTestActive();
        this.beanManager = beanManager;
        this.testInformation = testInformation;
    }

    @Override
    public synchronized void onMockCreated(Object mock, MockCreationSettings settings) {
        try {
            register(settings.getTypeToMock(), mock);
        } catch (UnsupportedOperationException uoe) {
            // IGNORE: no test is active
        }
    }

    /**
     * Let the given object replace the bean of the given class in the running test, like a Mockito mock does.
     * <p>
     * Use this for mocks that are not created by Mockito, for example by another mocking framework, or for
     * hand-written fakes. Every call to the bean of {@code beanClass} is then redirected to {@code mock}. The mock is
     * removed when the test finishes, or earlier with {@link #removeMock(Class, Object)}.
     * </p>
     *
     * @param beanClass the class of the bean, exactly as it is declared, not an interface or a superclass of it.
     * @param mock      the object that receives the calls. It must be an instance of {@code beanClass}.
     * @param <T>       type of the bean.
     * @throws CdiTestException         if no test is running.
     * @throws IllegalArgumentException if {@code mock} is no instance of {@code beanClass}.
     */
    public synchronized <T> void addMock(Class<T> beanClass, T mock) {
        if (!beanClass.isInstance(mock)) {
            throw new IllegalArgumentException(mock + " is no instance of " + beanClass.getName());
        }
        if (testInformation.getActiveTest() == null) {
            throw new CdiTestException("A mock of " + beanClass.getName() + " can only be added while a test runs.");
        }
        register(beanClass, mock);
    }

    /**
     * Stop redirecting calls on the bean of the given class to the given mock.
     *
     * @param beanClass the class given to {@link #addMock(Class, Object)}.
     * @param mock      the mock given to {@link #addMock(Class, Object)}.
     * @return true if the mock was registered for this class in the running test.
     */
    public synchronized boolean removeMock(Class<?> beanClass, Object mock) {
        Map<Class<?>, List<Object>> mocks = currentMockSet();
        List<Object> mocksOfClass = mocks.get(beanClass);
        if (mocksOfClass == null || !mocksOfClass.removeIf(registered -> registered == mock)) {
            return false;
        }
        if (mocksOfClass.isEmpty()) {
            mocks.remove(beanClass);
        }
        return true;
    }

    private void register(Class<?> beanClass, Object mock) {
        currentMockSet().computeIfAbsent(beanClass, k -> new ArrayList<>()).add(mock);
    }

    /**
     * The mock that replaces the bean of the given class in the running test.
     *
     * @param javaClass class of the bean.
     * @param <T>       type of the bean.
     * @return the mock, or null if there is none.
     * @throws CdiTestException if the test created more than one mock of this class, because any of them could be
     *                          meant. Several mocks of one type are fine as long as no bean of that class is called.
     */
    @SuppressWarnings("unchecked")
    public synchronized <T> T mock(Class<T> javaClass) {
        List<Object> mocks = currentMockSet().get(javaClass);
        if (mocks == null) {
            return null;
        }
        if (mocks.size() > 1) {
            throw new CdiTestException("This test created " + mocks.size() + " mocks of " + javaClass.getName()
                                       + ". A call to the bean of this class cannot be redirected, because any of"
                                       + " them could be meant. Use only one mock for a class that is a bean.");
        }
        return (T) mocks.get(0);
    }

    /**
     * Check if mock for the given class is enabled.
     *
     * @param javaClass clazz for which check is performed.
     * @return true if the mock was enabled for this test.
     */
    public synchronized boolean isMockEnabled(Class<?> javaClass) {
        return currentMockSet().containsKey(javaClass);
    }

    /**
     * Check if alternative for the given class is enabled.
     *
     * @param javaClass clazz for which check is performed.
     * @return true if {@link #activateAlternative} was called before.
     */
    public synchronized boolean isAlternativeEnabled(Class<?> javaClass) {
        return alternativeFor(javaClass) != null;
    }

    public synchronized Class<?> alternativeFor(Class<?> javaClass) {
        for (Class<?> alternative : currentAlternativesSet()) {
            ActivatableTestImplementation activatableTestImplementation = beanManager.getExtension(TestScopeExtension.class)
                    .annotationsFor(alternative);
            for (Class<?> overridden : activatableTestImplementation.value()) {
                if (overridden.equals(javaClass)) {
                    return alternative;
                }
            }
        }
        return null;
    }

    private Map<Class<?>, List<Object>> currentMockSet() {
        return currentElement(activeMocksByTestClass);
    }

    private Set<Class<?>> currentAlternativesSet() {
        return currentElement(activeAlternativesByTestClass);
    }

    private <V> V currentElement(Map<Class<?>, V> classMap) {
        Class<?> activeTest = testInformation.getActiveTest();
        if (activeTest == null) {
            return classMap.get(Object.class);
        } else {
            assertTestClassRegistered(activeTest);
            return classMap.get(activeTest);
        }
    }

    private void setUpEmptyElementsForNotTestActive() {
        activeAlternativesByTestClass.put(Object.class, Collections.emptySet());
        activeMocksByTestClass.put(Object.class, Collections.emptyMap());
    }

    protected synchronized void finished(@Observes @TestEvent(TestState.FINISHING) ExtensionContext testContext) {
        currentMockSet().clear();
        currentAlternativesSet().clear();
        setUpEmptyElementsForNotTestActive();
    }


    public synchronized void activateAlternative(Class<?> alternativeType) {
        currentAlternativesSet().add(alternativeType);
    }

    private void assertTestClassRegistered(Class<?> testToActivate) {
        activeMocksByTestClass.computeIfAbsent(testToActivate, k -> new HashMap<>());
        activeAlternativesByTestClass.computeIfAbsent(testToActivate, k -> new HashSet<>());
    }
}
