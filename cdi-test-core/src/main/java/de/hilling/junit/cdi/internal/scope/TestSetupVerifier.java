package de.hilling.junit.cdi.internal.scope;

import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import jakarta.enterprise.inject.spi.BeanManager;
import jakarta.enterprise.inject.spi.InjectionPoint;
import jakarta.inject.Inject;

import java.lang.annotation.Annotation;
import java.lang.reflect.Field;
import java.lang.reflect.Member;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.platform.commons.support.HierarchyTraversalMode;
import org.junit.platform.commons.support.ReflectionSupport;

import de.hilling.junit.cdi.CdiTestException;
import de.hilling.junit.cdi.ContextControlWrapper;
import de.hilling.junit.cdi.InvocationTargetManager;
import de.hilling.junit.cdi.annotations.ActivatableTestImplementation;
import de.hilling.junit.cdi.annotations.BypassTestInterceptor;
import de.hilling.junit.cdi.internal.scope.annotationreplacement.AnnotationReplacementHolder;
import de.hilling.junit.cdi.scope.TestSuiteScoped;

/**
 * Reports mistakes in the set-up of a test that would otherwise let the test run in a different way than written, for
 * example with the real bean instead of a test implementation. Every mistake is reported with a
 * {@link CdiTestException} that says what is wrong and what to do.
 * <p>
 * Mocks are checked where they are registered, see {@link MockTargets} and
 * {@link InvocationTargetManager#addMocksInFields(Object)}.
 * </p>
 */
@BypassTestInterceptor
@TestSuiteScoped
public class TestSetupVerifier {

    private final BeanManager beanManager;
    private final MockTargets mockTargets;

    private final Set<Class<?>>              verifiedTestClasses = new HashSet<>();
    private final Map<Class<?>, Set<Member>> injectedMembers     = new HashMap<>();

    @Inject
    public TestSetupVerifier(BeanManager beanManager, MockTargets mockTargets) {
        this.beanManager = beanManager;
        this.mockTargets = mockTargets;
    }

    /**
     * Check the classes of the test instances before the instances are injected.
     *
     * @param testClasses classes of the test instances, for a {@code @Nested} test also those of the enclosing
     *                    instances.
     */
    public synchronized void testStarting(List<Class<?>> testClasses) {
        for (Class<?> testClass : testClasses) {
            if (!verifiedTestClasses.contains(testClass)) {
                verifyTestClass(testClass);
                verifiedTestClasses.add(testClass);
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
        if (!mockTargets.isBeanClass(replaced)) {
            return "it replaces " + replaced.getName() + ", but there is no bean of this class.";
        }
        String reason = extension().whyNotReplaceable(replaced);
        if (reason != null) {
            return "calls to " + replaced.getName() + " cannot be redirected, because " + reason + ".";
        }
        return null;
    }

    private String beanClassesOf(Class<?> type) {
        Set<String> names = mockTargets.beanClassesOf(type);
        return names.isEmpty() ? "" : ", for example " + String.join(" or ", names);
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

    private static Object valueOf(Field field, Object instance) {
        try {
            field.setAccessible(true);
            return field.get(instance);
        } catch (IllegalAccessException | RuntimeException e) {
            // cannot tell; do not report
            return instance;
        }
    }
}
