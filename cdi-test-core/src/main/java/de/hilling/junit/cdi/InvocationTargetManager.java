package de.hilling.junit.cdi;

import jakarta.enterprise.event.Observes;
import jakarta.enterprise.inject.spi.BeanManager;
import jakarta.enterprise.inject.spi.InjectionPoint;
import jakarta.inject.Inject;

import java.lang.annotation.Annotation;
import java.lang.reflect.Field;
import java.lang.reflect.Member;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import org.junit.jupiter.api.extension.ExtensionContext;
import org.junit.platform.commons.support.HierarchyTraversalMode;
import org.junit.platform.commons.support.ReflectionSupport;
import org.mockito.Mockito;
import org.mockito.listeners.MockCreationListener;
import org.mockito.mock.MockCreationSettings;

import de.hilling.junit.cdi.annotations.ActivatableTestImplementation;
import de.hilling.junit.cdi.annotations.BypassTestInterceptor;
import de.hilling.junit.cdi.internal.scope.MockTargets;
import de.hilling.junit.cdi.internal.scope.TestInformation;
import de.hilling.junit.cdi.internal.scope.TestScopeExtension;
import de.hilling.junit.cdi.lifecycle.TestEvent;
import de.hilling.junit.cdi.scope.TestState;
import de.hilling.junit.cdi.scope.TestSuiteScoped;

/**
 * Book keeping for mocks.
 * <p>
 * Mockito mocks are registered automatically: a mock created while a test runs replaces the bean of exactly its class,
 * and a mock in a field of the test instance replaces the bean behind the type of the field, also if that is an
 * interface or a superclass (see {@link #addMocksInFields(Object)}). A mock or fake created in another way, for
 * example by another mocking framework, can be registered with {@link #addMock(Class, Object)}. All mocks are
 * forgotten when the test finishes.
 * </p>
 */
@BypassTestInterceptor
@TestSuiteScoped
public class InvocationTargetManager implements MockCreationListener {

    private static final String VALUE_HINT = " If the mock is only a value for objects that you create yourself and"
                                             + " should replace no bean, create it in the test method instead of in a"
                                             + " field.";

    private final BeanManager     beanManager;
    private final TestInformation testInformation;
    private final MockTargets     mockTargets;

    private final Map<Class<?>, Map<Class<?>, List<Object>>> activeMocksByTestClass    = new HashMap<>();
    private final Map<Class<?>, Set<Class<?>>>         activeAlternativesByTestClass = new HashMap<>();
    private final Map<Class<?>, Set<Member>>           injectedMembers               = new HashMap<>();

    @Inject
    public InvocationTargetManager(BeanManager beanManager, TestInformation testInformation, MockTargets mockTargets) {
        setUpEmptyElementsForNotTestActive();
        this.beanManager = beanManager;
        this.testInformation = testInformation;
        this.mockTargets = mockTargets;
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
     * Let the given object replace a bean in the running test, like a Mockito mock in a field of the test does.
     * <p>
     * Use this for mocks that are not created by Mockito, for example by another mocking framework, or for
     * hand-written fakes. Every call to the bean is then redirected to {@code mock}. The mock is removed when the test
     * finishes, or earlier with {@link #removeMock(Class, Object)}.
     * </p>
     *
     * @param type the class of the bean, or an interface or a superclass of it. For an interface or a superclass, the
     *             bean that {@code @Inject} of this type gets is replaced.
     * @param mock the object that receives the calls. It must be an instance of {@code type}.
     * @param <T>  type of the bean.
     * @throws CdiTestException         if no test is running, or if the mock cannot replace a bean: there is no bean of
     *                                  this type or several, the bean comes from a producer, or calls to it cannot be
     *                                  redirected.
     * @throws IllegalArgumentException if {@code mock} is no instance of {@code type}.
     */
    public synchronized <T> void addMock(Class<T> type, T mock) {
        if (!type.isInstance(mock)) {
            throw new IllegalArgumentException(mock + " is no instance of " + type.getName());
        }
        if (testInformation.getActiveTest() == null) {
            throw new CdiTestException("A mock of " + type.getName() + " can only be added while a test runs.");
        }
        String description = "The mock " + mock + " given to addMock for " + type.getName();
        Class<?> beanClass = mockTargets.beanClassFor(type, new Annotation[0], description);
        if (beanClass == null) {
            throw new CdiTestException(description + " has no effect, because there is no bean of type "
                                       + type.getName() + ".");
        }
        redirect(beanClass, mock, description);
    }

    /**
     * Let the Mockito mocks in the fields of a test instance replace the beans behind the types of the fields. A
     * field type that is no bean type is fine: the mock is a plain collaborator then. Static fields, injected fields
     * and fields of a type in {@code java} or {@code javax} are skipped. {@link CdiTestJunitExtension} calls this
     * right before each test method, after the {@code @BeforeEach} methods.
     *
     * @param testInstance a test instance.
     * @throws CdiTestException if a mock in a field cannot replace the bean behind its type, for the same reasons as
     *                          in {@link #addMock(Class, Object)}.
     */
    public synchronized void addMocksInFields(Object testInstance) {
        Class<?> testClass = testInstance.getClass();
        Set<Member> injected = injectedMembers.computeIfAbsent(testClass, InvocationTargetManager::injectedMembers);
        for (Field field : ReflectionSupport.findFields(testClass, field -> isMockField(field, injected),
                                                        HierarchyTraversalMode.TOP_DOWN)) {
            Object value = ReflectionSupport.tryToReadFieldValue(field, testInstance).toOptional().orElse(null);
            if (value == null || !Mockito.mockingDetails(value).isMock()) {
                continue;
            }
            String description = "The mock in field " + field.getName() + " of " + field.getDeclaringClass().getName();
            try {
                Class<?> beanClass = mockTargets.beanClassFor(field.getGenericType(), qualifiers(field), description);
                if (beanClass != null) {
                    redirect(beanClass, value, description);
                }
            } catch (CdiTestException e) {
                throw new CdiTestException(e.getMessage() + VALUE_HINT, e);
            }
        }
    }

    /**
     * Stop redirecting calls to the given mock.
     *
     * @param type the class given to {@link #addMock(Class, Object)}.
     * @param mock the mock given to {@link #addMock(Class, Object)}.
     * @return true if the mock was registered in the running test.
     */
    public synchronized boolean removeMock(Class<?> type, Object mock) {
        boolean removed = false;
        Iterator<List<Object>> entries = currentMockSet().values().iterator();
        while (entries.hasNext()) {
            List<Object> mocksOfClass = entries.next();
            removed |= mocksOfClass.removeIf(registered -> registered == mock);
            if (mocksOfClass.isEmpty()) {
                entries.remove();
            }
        }
        return removed;
    }

    private void redirect(Class<?> beanClass, Object mock, String description) {
        if (isAlternativeEnabled(beanClass)) {
            throw new CdiTestException(description + " has no effect, because this test also activates test"
                                       + " implementation " + alternativeFor(beanClass).getName() + " for "
                                       + beanClass.getName() + ", and the test implementation wins. Use either the mock"
                                       + " or the test implementation.");
        }
        register(beanClass, mock);
    }

    private void register(Class<?> beanClass, Object mock) {
        List<Object> mocks = currentMockSet().computeIfAbsent(beanClass, k -> new ArrayList<>());
        if (mocks.stream().noneMatch(registered -> registered == mock)) {
            mocks.add(mock);
        }
    }

    private boolean isMockField(Field field, Set<Member> injected) {
        if (Modifier.isStatic(field.getModifiers()) || injected.contains(field)) {
            return false;
        }
        String typeName = field.getType().getName();
        return !typeName.startsWith("java.") && !typeName.startsWith("javax.");
    }

    private Annotation[] qualifiers(Field field) {
        return Arrays.stream(field.getAnnotations())
                     .filter(annotation -> beanManager.isQualifier(annotation.annotationType()))
                     .toArray(Annotation[]::new);
    }

    private static Set<Member> injectedMembers(Class<?> testClass) {
        return ContextControlWrapper.getInstance()
                                    .getInjectionPoints(testClass)
                                    .stream()
                                    .map(InjectionPoint::getMember)
                                    .collect(Collectors.toSet());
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
