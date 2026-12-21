package de.hilling.junit.cdi.internal.scope;

import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import jakarta.enterprise.inject.Any;
import jakarta.enterprise.inject.spi.Bean;
import jakarta.enterprise.inject.spi.BeanManager;
import jakarta.enterprise.inject.spi.InjectionPoint;
import jakarta.inject.Inject;

import java.lang.annotation.Annotation;
import java.lang.reflect.Field;
import java.lang.reflect.Member;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import org.jboss.weld.bean.AbstractClassBean;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.platform.commons.support.HierarchyTraversalMode;
import org.junit.platform.commons.support.ReflectionSupport;
import org.mockito.listeners.MockCreationListener;
import org.mockito.mock.MockCreationSettings;

import de.hilling.junit.cdi.CdiTestException;
import de.hilling.junit.cdi.ContextControlWrapper;
import de.hilling.junit.cdi.InvocationTargetManager;
import de.hilling.junit.cdi.annotations.ActivatableTestImplementation;
import de.hilling.junit.cdi.annotations.BypassTestInterceptor;
import de.hilling.junit.cdi.internal.scope.annotationreplacement.AnnotationReplacementHolder;
import de.hilling.junit.cdi.internal.util.ReflectionsUtils;
import de.hilling.junit.cdi.scope.TestSuiteScoped;

/**
 * Reports mistakes in the set-up of a test that would otherwise let the test run in a different way than written, for
 * example with the real bean instead of a mock. Every mistake is reported with a {@link CdiTestException} that says
 * what is wrong and what to do.
 * <p>
 * A mock is checked only if its type is "aimed at" a bean the test uses: some injection point that the test instance
 * reaches, directly or through the beans injected into it, has the mocked type, or resolves to a bean of the mocked
 * class. A mock of any other type is a plain collaborator and always fine. Mocks that the container creates itself, for
 * example in a producer method, are the bean and not checked either.
 * </p>
 */
@BypassTestInterceptor
@TestSuiteScoped
public class TestSetupVerifier implements MockCreationListener {

    private final BeanManager             beanManager;
    private final InvocationTargetManager invocationTargetManager;

    private final Set<Class<?>>                      verifiedTestClasses = new HashSet<>();
    private final Map<List<Class<?>>, List<Target>>  targetsByTest       = new HashMap<>();
    private final Map<Class<?>, Set<Member>>         injectedMembers     = new HashMap<>();
    private final List<Class<?>>                     mocksBeforeTest     = new ArrayList<>();
    private       Map<Class<?>, List<Bean<?>>>       classBeans;
    /**
     * The injection points the running test reaches; null if no test is running.
     */
    private       List<Target>                       targets;

    @Inject
    public TestSetupVerifier(BeanManager beanManager, InvocationTargetManager invocationTargetManager) {
        this.beanManager = beanManager;
        this.invocationTargetManager = invocationTargetManager;
    }

    /**
     * Check the classes of the test instances and the mocks created since the last test, before the instances are
     * injected.
     *
     * @param testClasses classes of the test instances, for a {@code @Nested} test also those of the enclosing
     *                    instances.
     */
    public synchronized void testStarting(List<Class<?>> testClasses) {
        List<Class<?>> earlyMocks = new ArrayList<>(mocksBeforeTest);
        mocksBeforeTest.clear();
        for (Class<?> testClass : testClasses) {
            if (!verifiedTestClasses.contains(testClass)) {
                verifyTestClass(testClass);
                verifiedTestClasses.add(testClass);
            }
        }
        targets = targetsByTest.computeIfAbsent(List.copyOf(testClasses), this::reachableTargets);
        for (Class<?> mockedType : earlyMocks) {
            if (!aimedAt(mockedType).isEmpty()) {
                throw new CdiTestException(mockBeforeTestMessage(mockedType));
            }
        }
    }

    /**
     * Check that the fields of a test instance that should have been injected are.
     *
     * @param testInstance a test instance after injection.
     */
    public synchronized void testInstanceInjected(Object testInstance) {
        Set<Class<? extends Annotation>> replaced = AnnotationReplacementHolder.getInstance()
                                                                               .annotationsReplacedBy(Inject.class);
        if (replaced.isEmpty()) {
            return;
        }
        Class<?> testClass = testInstance.getClass();
        Set<Member> injected = injectedMembers.computeIfAbsent(testClass, TestSetupVerifier::injectedMembers);
        for (Field field : ReflectionSupport.findFields(testClass, field -> true, HierarchyTraversalMode.TOP_DOWN)) {
            if (Modifier.isStatic(field.getModifiers()) || injected.contains(field)) {
                continue;
            }
            for (Class<? extends Annotation> annotation : replaced) {
                if (field.isAnnotationPresent(annotation) && valueOf(field, testInstance) == null) {
                    throw new CdiTestException(
                            "Field " + field.getName() + " of test class " + testClass.getName() + " is annotated with @"
                            + annotation.getName() + ", which cdi-test turns into @Inject, but the field was not injected."
                            + " cdi-test changes the annotation only in a test class that is a bean with a public"
                            + " constructor without parameters. A class that is not public, a @Nested class and a test"
                            + " class with a qualifier are not. Annotate the field with @Inject instead, or make the"
                            + " class public.");
                }
            }
        }
    }

    /**
     * Check the test implementations a test activates.
     *
     * @param testImplementations classes annotated with {@link ActivatableTestImplementation}.
     */
    public synchronized void verifyTestImplementations(Collection<Class<?>> testImplementations) {
        Map<Class<?>, Class<?>> replacedBy = new HashMap<>();
        for (Class<?> testImplementation : testImplementations) {
            ActivatableTestImplementation annotation = extension().annotationsFor(testImplementation);
            if (annotation == null) {
                throw new CdiTestException(
                        "Test implementation " + testImplementation.getName() + " is no bean, so it cannot replace"
                        + " anything. Check that its archive has a beans.xml and that it is not vetoed.");
            }
            for (Class<?> replaced : annotation.value()) {
                String problem = replacementProblem(replaced);
                if (problem != null) {
                    throw new CdiTestException(
                            "Test implementation " + testImplementation.getName() + " cannot take effect: " + problem);
                }
                Class<?> other = replacedBy.put(replaced, testImplementation);
                if (other != null && !other.equals(testImplementation)) {
                    throw new CdiTestException(
                            "This test activates two test implementations of " + replaced.getName() + ": "
                            + other.getName() + " and " + testImplementation.getName()
                            + ". Only one of them can be used. Inject only one of them into the test.");
                }
            }
        }
    }

    /**
     * Forget the running test.
     */
    public synchronized void testFinished() {
        targets = null;
        mocksBeforeTest.clear();
    }

    /**
     * Forget mocks created outside a test, for example in {@code @AfterAll} methods.
     */
    public synchronized void clearMocksBeforeTest() {
        mocksBeforeTest.clear();
    }

    @Override
    public synchronized void onMockCreated(Object mock, MockCreationSettings settings) {
        Class<?> mockedType = settings.getTypeToMock();
        if (createdByTheContainer()) {
            return;
        }
        if (targets == null) {
            mocksBeforeTest.add(mockedType);
            return;
        }
        List<Target> aimed = aimedAt(mockedType);
        if (aimed.isEmpty()) {
            return;
        }
        if (invocationTargetManager.isAlternativeEnabled(mockedType)) {
            throw new CdiTestException(
                    "The mock of " + mockedType.getName() + " has no effect, because this test also activates test"
                    + " implementation " + invocationTargetManager.alternativeFor(mockedType).getName()
                    + " for it, and the test implementation wins. Use either the mock or the test implementation.");
        }
        for (Target target : aimed) {
            if (target.bean.getBeanClass().equals(mockedType) && isRedirectable(mockedType)) {
                return;
            }
        }
        throw new CdiTestException(ineffectiveMockMessage(mockedType, aimed));
    }

    private void verifyTestClass(Class<?> testClass) {
        for (Class<?> clazz = testClass; clazz != null && clazz != Object.class; clazz = clazz.getSuperclass()) {
            for (Field field : clazz.getDeclaredFields()) {
                if (Modifier.isStatic(field.getModifiers()) && field.isAnnotationPresent(Inject.class)) {
                    throw new CdiTestException(
                            "Field " + field.getName() + " of test class " + clazz.getName() + " is static and annotated"
                            + " with @Inject. The container does not inject static fields. Remove static.");
                }
            }
            for (Method method : clazz.getDeclaredMethods()) {
                verifyTestClassMethod(clazz, method);
            }
        }
    }

    private void verifyTestClassMethod(Class<?> clazz, Method method) {
        if (Modifier.isStatic(method.getModifiers()) && method.isAnnotationPresent(Inject.class)) {
            throw new CdiTestException(
                    "Method " + method.getName() + " of test class " + clazz.getName() + " is static and annotated with"
                    + " @Inject. The container does not call static methods. Remove static.");
        }
        if (method.isAnnotationPresent(PostConstruct.class) && !method.isAnnotationPresent(BeforeEach.class)) {
            throw new CdiTestException(
                    "Method " + method.getName() + " of test class " + clazz.getName() + " is annotated with"
                    + " @PostConstruct, but cdi-test does not call @PostConstruct methods of a test class."
                    + " Use @BeforeEach instead.");
        }
        if (method.isAnnotationPresent(PreDestroy.class) && !method.isAnnotationPresent(AfterEach.class)) {
            throw new CdiTestException(
                    "Method " + method.getName() + " of test class " + clazz.getName() + " is annotated with"
                    + " @PreDestroy, but cdi-test does not call @PreDestroy methods of a test class."
                    + " Use @AfterEach instead.");
        }
    }

    private String replacementProblem(Class<?> replaced) {
        if (replaced.equals(Object.class)) {
            return "it names no class to replace. Without value(), the superclass is replaced, and the superclass of"
                   + " this class is Object. Name the bean classes to replace in @ActivatableTestImplementation(value"
                   + " = ...).";
        }
        if (replaced.isInterface()) {
            return "it names the interface " + replaced.getName() + ", but calls are redirected by the class of the"
                   + " bean, so an interface has no effect. Name the bean class instead" + beanClassesOf(replaced) + ".";
        }
        if (!classBeans().containsKey(replaced)) {
            return "it replaces " + replaced.getName() + ", but there is no bean of this class.";
        }
        if (!isRedirectable(replaced)) {
            return "calls to " + replaced.getName() + " cannot be redirected, because " + whyNotRedirectable(replaced)
                   + ".";
        }
        return null;
    }

    private String beanClassesOf(Class<?> type) {
        Set<String> names = new LinkedHashSet<>();
        for (Map.Entry<Class<?>, List<Bean<?>>> entry : classBeans().entrySet()) {
            if (type.isAssignableFrom(entry.getKey()) && !entry.getKey().isAnnotationPresent(
                    ActivatableTestImplementation.class)) {
                names.add(entry.getKey().getName());
            }
        }
        return names.isEmpty() ? "" : ", for example " + String.join(" or ", names);
    }

    private String mockBeforeTestMessage(Class<?> mockedType) {
        return "A mock of " + mockedType.getName() + " was created before the test started, so it is not used for"
               + " calls to the bean. This happens for a mock created in a field initializer, a constructor or a"
               + " @BeforeAll method, and for @Mock fields if the MockitoExtension is registered before the"
               + " CdiTestJunitExtension. Create the mock in the test or in a @BeforeEach method, and register the"
               + " MockitoExtension after the CdiTestJunitExtension.";
    }

    private String ineffectiveMockMessage(Class<?> mockedType, List<Target> aimed) {
        StringBuilder message = new StringBuilder();
        message.append("The mock of ").append(mockedType.getName()).append(" has no effect, so the real bean is called.")
               .append(" cdi-test replaces a bean only by a mock of the bean's own class.");
        Set<Class<?>> beanClasses = new LinkedHashSet<>();
        for (Target target : aimed) {
            beanClasses.add(target.bean.getBeanClass());
        }
        for (Class<?> beanClass : beanClasses) {
            if (beanClass.equals(mockedType)) {
                message.append(" Calls to ").append(beanClass.getSimpleName())
                       .append(" cannot be redirected to a mock, because ").append(whyNotRedirectable(beanClass))
                       .append('.');
            } else if (isRedirectable(beanClass)) {
                message.append(" ").append(mockedType.getSimpleName()).append(" is injected as a bean of class ")
                       .append(beanClass.getName()).append(": mock ").append(beanClass.getSimpleName())
                       .append(" instead.");
            } else {
                message.append(" ").append(mockedType.getSimpleName()).append(" is injected as a bean of class ")
                       .append(beanClass.getName()).append(", which cannot be replaced by a mock, because ")
                       .append(whyNotRedirectable(beanClass)).append('.');
            }
        }
        return message.toString();
    }

    private String whyNotRedirectable(Class<?> beanClass) {
        if (beanClass.getName().indexOf('$') >= 0) {
            return "it is a nested class or its name contains '$'; move it to a top level class";
        }
        if (beanClass.isAnnotationPresent(ActivatableTestImplementation.class)) {
            return "it is a test implementation";
        }
        if (beanClass.isAnnotationPresent(BypassTestInterceptor.class)) {
            return "it is annotated with @BypassTestInterceptor";
        }
        if (ReflectionsUtils.isSystemClass(beanClass)) {
            return "cdi-test never redirects calls to classes in package " + beanClass.getPackageName();
        }
        if (Modifier.isFinal(beanClass.getModifiers())) {
            return "the class is final";
        }
        if (!ReflectionsUtils.hasPublicConstructor(beanClass)) {
            return "it has no public constructor without parameters";
        }
        if (ReflectionsUtils.hasFinalMethods(beanClass)) {
            return "it has a public final method";
        }
        return "cdi-test did not mark it as replaceable";
    }

    /**
     * Calls to beans of this class pass the {@link CallRedirectionInterceptor}, which finds them by their class.
     */
    private boolean isRedirectable(Class<?> beanClass) {
        // the interceptor cuts the class name at the first '$' to find the class of the bean
        return extension().isReplaceable(beanClass) && beanClass.getName().indexOf('$') < 0;
    }

    private List<Target> aimedAt(Class<?> mockedType) {
        List<Target> aimed = new ArrayList<>();
        for (Target target : targets) {
            if (target.bean instanceof AbstractClassBean
                && (mockedType.equals(target.rawType) || mockedType.equals(target.bean.getBeanClass()))) {
                aimed.add(target);
            }
        }
        return aimed;
    }

    private List<Target> reachableTargets(List<Class<?>> testClasses) {
        Deque<InjectionPoint> todo = new ArrayDeque<>();
        for (Class<?> testClass : testClasses) {
            todo.addAll(ContextControlWrapper.getInstance().getInjectionPoints(testClass));
        }
        List<Target> result = new ArrayList<>();
        Set<Bean<?>> visited = new HashSet<>();
        while (!todo.isEmpty()) {
            InjectionPoint injectionPoint = todo.pop();
            Bean<?> bean = resolve(injectionPoint);
            if (bean != null) {
                result.add(new Target(rawType(injectionPoint.getType()), bean));
                if (visited.add(bean)) {
                    todo.addAll(bean.getInjectionPoints());
                }
            }
        }
        return result;
    }

    private Bean<?> resolve(InjectionPoint injectionPoint) {
        if (injectionPoint.isDelegate()) {
            return null;
        }
        try {
            Annotation[] qualifiers = injectionPoint.getQualifiers().toArray(new Annotation[0]);
            return beanManager.resolve(beanManager.getBeans(injectionPoint.getType(), qualifiers));
        } catch (RuntimeException e) {
            // not resolvable, for example in a test class that is no bean; the injection reports it
            return null;
        }
    }

    private Map<Class<?>, List<Bean<?>>> classBeans() {
        if (classBeans == null) {
            classBeans = new HashMap<>();
            for (Bean<?> bean : beanManager.getBeans(Object.class, Any.Literal.INSTANCE)) {
                if (bean instanceof AbstractClassBean) {
                    classBeans.computeIfAbsent(bean.getBeanClass(), k -> new ArrayList<>()).add(bean);
                }
            }
        }
        return classBeans;
    }

    private TestScopeExtension extension() {
        return beanManager.getExtension(TestScopeExtension.class);
    }

    private static Set<Member> injectedMembers(Class<?> testClass) {
        return ContextControlWrapper.getInstance()
                                    .getInjectionPoints(testClass)
                                    .stream()
                                    .map(InjectionPoint::getMember)
                                    .collect(Collectors.toSet());
    }

    private static Class<?> rawType(Type type) {
        if (type instanceof Class) {
            return (Class<?>) type;
        } else if (type instanceof ParameterizedType) {
            return rawType(((ParameterizedType) type).getRawType());
        } else {
            return null;
        }
    }

    private static Object valueOf(Field field, Object instance) {
        try {
            field.setAccessible(true);
            return field.get(instance);
        } catch (IllegalAccessException | RuntimeException e) {
            // cannot tell; do not report
            return instance;
        }
    }

    /**
     * True while the container creates a bean, for example in a producer method that returns a mock. Such a mock is the
     * bean itself.
     */
    private static boolean createdByTheContainer() {
        return StackWalker.getInstance()
                          .walk(frames -> frames.anyMatch(frame -> frame.getClassName().startsWith("org.jboss.weld.")
                                                                   && ("create".equals(frame.getMethodName())
                                                                       || "produce".equals(frame.getMethodName()))));
    }

    private static final class Target {
        private final Class<?> rawType;
        private final Bean<?>  bean;

        private Target(Class<?> rawType, Bean<?> bean) {
            this.rawType = rawType;
            this.bean = bean;
        }
    }
}
