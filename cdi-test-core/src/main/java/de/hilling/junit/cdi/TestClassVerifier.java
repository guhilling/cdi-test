package de.hilling.junit.cdi;

import jakarta.enterprise.inject.spi.BeanManager;
import jakarta.inject.Inject;

import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import de.hilling.junit.cdi.annotations.BypassTestInterceptor;

/**
 * Checks that a test class is set up in a way cdi-test supports, and says what is wrong if it is not.
 * <p>
 * cdi-test lets the container create a second instance of the test class and copies the injected fields to the
 * instance JUnit uses. So only field injection reaches the test, and the test class has to be a bean.
 * </p>
 */
@BypassTestInterceptor
class TestClassVerifier {

    private final BeanManager   beanManager;
    private final Set<Class<?>> verified = ConcurrentHashMap.newKeySet();

    TestClassVerifier(BeanManager beanManager) {
        this.beanManager = beanManager;
    }

    /**
     * Verify the given test class. A class that passed is not checked again.
     *
     * @param testClass class of the test instance.
     * @throws CdiTestException if the class uses something cdi-test does not support.
     */
    void verify(Class<?> testClass) {
        if (verified.contains(testClass)) {
            return;
        }
        verifyIsBean(testClass);
        for (Class<?> type = testClass; type != null && type != Object.class; type = type.getSuperclass()) {
            verifyNoInitializerMethods(testClass, type);
        }
        verifyNoConstructorInjection(testClass);
        verified.add(testClass);
    }

    private void verifyIsBean(Class<?> testClass) {
        if (beanManager.getBeans(testClass).isEmpty()) {
            String hint;
            if (testClass.isMemberClass() && !java.lang.reflect.Modifier.isStatic(testClass.getModifiers())) {
                hint = "It is an inner class, which cannot be a bean; @Nested test classes are not supported.";
            } else {
                hint = "Check that the test classes are in a bean archive (META-INF/beans.xml in the test resources)"
                       + " and that the class is not excluded or vetoed.";
            }
            throw new CdiTestException("Test class " + testClass.getName() + " is not a CDI bean, so cdi-test"
                                       + " cannot resolve its injected fields. " + hint);
        }
    }

    private void verifyNoInitializerMethods(Class<?> testClass, Class<?> declaringClass) {
        for (Method method : declaringClass.getDeclaredMethods()) {
            if (method.isAnnotationPresent(Inject.class)) {
                throw new CdiTestException("Test class " + testClass.getName() + " has the @Inject method "
                                           + declaringClass.getSimpleName() + "." + method.getName() + "()."
                                           + " cdi-test supports only field injection in test classes: the method"
                                           + " would be called on another instance than the one that runs the test.");
            }
        }
    }

    private void verifyNoConstructorInjection(Class<?> testClass) {
        for (Constructor<?> constructor : testClass.getDeclaredConstructors()) {
            if (constructor.isAnnotationPresent(Inject.class)) {
                throw new CdiTestException("Test class " + testClass.getName() + " has an @Inject constructor."
                                           + " cdi-test supports only field injection in test classes: JUnit"
                                           + " creates the instance that runs the test.");
            }
        }
    }
}
