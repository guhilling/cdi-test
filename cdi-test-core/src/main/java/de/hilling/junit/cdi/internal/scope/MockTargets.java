package de.hilling.junit.cdi.internal.scope;

import jakarta.enterprise.inject.AmbiguousResolutionException;
import jakarta.enterprise.inject.Any;
import jakarta.enterprise.inject.spi.Bean;
import jakarta.enterprise.inject.spi.BeanManager;
import jakarta.inject.Inject;

import java.lang.annotation.Annotation;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.util.HashSet;
import java.util.Set;
import java.util.TreeSet;

import org.jboss.weld.bean.AbstractClassBean;

import de.hilling.junit.cdi.CdiTestException;
import de.hilling.junit.cdi.annotations.ActivatableTestImplementation;
import de.hilling.junit.cdi.annotations.BypassTestInterceptor;
import de.hilling.junit.cdi.scope.TestSuiteScoped;

/**
 * Decides which bean a mock replaces. This is the same for every way a mock enters a test: a mock in a field of the
 * test and a mock given to {@link de.hilling.junit.cdi.InvocationTargetManager#addMock(Class, Object)}.
 * <ul>
 *     <li>A mock of the class of a bean replaces that bean.</li>
 *     <li>A mock of an interface or a superclass replaces the bean that {@code @Inject} of that type (and of the
 *     qualifiers of the field) gets, if there is exactly one.</li>
 * </ul>
 * Calls are redirected by the class of the bean, so the bean must be one of a class that cdi-test can redirect.
 */
@BypassTestInterceptor
@TestSuiteScoped
public class MockTargets {

    private final BeanManager   beanManager;
    private       Set<Class<?>> classBeans;

    @Inject
    public MockTargets(BeanManager beanManager) {
        this.beanManager = beanManager;
    }

    /**
     * @param type       the type of the mock: of the field, or the class given to {@code addMock}.
     * @param qualifiers qualifiers of the field, may be empty.
     * @param mock       says which mock this is, for messages, for example "The mock in field x of Test".
     * @return the class of the bean the mock replaces, or null if no bean has this type.
     * @throws CdiTestException if the mock cannot replace a bean: several beans fit, the bean comes from a producer or
     *                          the container, or calls to it cannot be redirected.
     */
    public synchronized Class<?> beanClassFor(Type type, Annotation[] qualifiers, String mock) {
        Class<?> rawType = rawType(type);
        if (rawType == null) {
            return null;
        }
        Class<?> beanClass = rawType;
        if (!classBeans().contains(rawType)) {
            Set<Bean<?>> beans = beans(type, qualifiers);
            if (beans.isEmpty()) {
                return null;
            }
            Bean<?> bean;
            try {
                bean = beanManager.resolve(beans);
            } catch (AmbiguousResolutionException e) {
                throw new CdiTestException(mock + " cannot replace a bean, because several beans have type "
                                           + type.getTypeName() + ": " + namesOf(beans)
                                           + ". Mock the class of the bean you mean instead.");
            }
            if (!(bean instanceof AbstractClassBean)) {
                throw new CdiTestException(mock + " has no effect, because the bean of type " + type.getTypeName()
                                           + " comes from a producer or from the container (" + bean + "). cdi-test"
                                           + " can only replace beans of a class. A @GlobalTestImplementation on the"
                                           + " producer replaces the bean in all tests.");
            }
            beanClass = bean.getBeanClass();
        }
        String reason = beanManager.getExtension(TestScopeExtension.class).whyNotReplaceable(beanClass);
        if (reason != null) {
            throw new CdiTestException(mock + " has no effect, because calls to the bean of class "
                                       + beanClass.getName() + " cannot be redirected: " + reason + ".");
        }
        return beanClass;
    }

    /**
     * @param beanClass a class.
     * @return true if there is a bean of exactly this class (no producer).
     */
    synchronized boolean isBeanClass(Class<?> beanClass) {
        return classBeans().contains(beanClass);
    }

    /**
     * @param type a type.
     * @return the classes of the beans that are assignable to the type.
     */
    synchronized Set<String> beanClassesOf(Class<?> type) {
        Set<String> names = new TreeSet<>();
        for (Class<?> beanClass : classBeans()) {
            if (type.isAssignableFrom(beanClass) && !beanClass.isAnnotationPresent(ActivatableTestImplementation.class)) {
                names.add(beanClass.getName());
            }
        }
        return names;
    }

    private Set<Bean<?>> beans(Type type, Annotation[] qualifiers) {
        try {
            return beanManager.getBeans(type, qualifiers);
        } catch (IllegalArgumentException e) {
            // for example a type variable in the type of a field of a generic test class
            return beanManager.getBeans(rawType(type), qualifiers);
        }
    }

    private Set<Class<?>> classBeans() {
        if (classBeans == null) {
            classBeans = new HashSet<>();
            for (Bean<?> bean : beanManager.getBeans(Object.class, Any.Literal.INSTANCE)) {
                if (bean instanceof AbstractClassBean) {
                    classBeans.add(bean.getBeanClass());
                }
            }
        }
        return classBeans;
    }

    private static String namesOf(Set<Bean<?>> beans) {
        Set<String> names = new TreeSet<>();
        for (Bean<?> bean : beans) {
            names.add(bean.getBeanClass().getName() + (bean instanceof AbstractClassBean ? "" : " (producer)"));
        }
        return String.join(", ", names);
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
}
