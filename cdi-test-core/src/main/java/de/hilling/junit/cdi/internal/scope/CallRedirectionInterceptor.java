package de.hilling.junit.cdi.internal.scope;

import jakarta.annotation.Priority;
import jakarta.enterprise.context.Dependent;
import jakarta.enterprise.inject.Instance;
import jakarta.enterprise.inject.Intercepted;
import jakarta.enterprise.inject.spi.Bean;
import jakarta.inject.Inject;
import jakarta.interceptor.AroundInvoke;
import jakarta.interceptor.Interceptor;
import jakarta.interceptor.InvocationContext;

import de.hilling.junit.cdi.CdiTestException;
import de.hilling.junit.cdi.ContextControlWrapper;
import de.hilling.junit.cdi.InvocationTargetManager;

import java.io.Serializable;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayDeque;
import java.util.Collections;
import java.util.Deque;

/**
 * Interceptor to redirect method calls to beans in testing depending on the test case.
 */
@Replaceable
@Interceptor
@Dependent
@Priority(0)
public class CallRedirectionInterceptor implements Serializable {
    private static final long serialVersionUID = 1L;

    @Inject
    private transient Instance<InvocationTargetManager> invocationTargetManager;

    /**
     * The bean whose calls this instance intercepts. Its class is the key for mocks and test implementations.
     */
    @Inject
    @Intercepted
    private transient Bean<?> interceptedBean;

    @AroundInvoke
    public Object invokeMockableBean(InvocationContext ctx) throws Throwable {
        if (interceptedBean == null) {
            return ctx.proceed();
        }
        Class<?> javaClass = interceptedBean.getBeanClass();
        if (invocationTargetManager.get().isAlternativeEnabled(javaClass)) {
            return callAlternative(ctx, javaClass);
        } else if (invocationTargetManager.get().isMockEnabled(javaClass)) {
            return callMock(ctx, javaClass);
        } else {
            return ctx.proceed();
        }
    }

    @SuppressWarnings("squid:S00112")
    private Object callAlternative(InvocationContext ctx, Class<?> javaClass) throws Throwable {
        Method method = ctx.getMethod();
        ContextControlWrapper controlWrapper = ContextControlWrapper.getInstance();
        Object alternative = controlWrapper.getContextualReference(invocationTargetManager.get().alternativeFor(javaClass));

        try {
            Method alternativeMethod = alternative.getClass().getMethod(method.getName(), method.getParameterTypes());
            return alternativeMethod.invoke(alternative, ctx.getParameters());
        } catch (NoSuchMethodException nme) {
            throw new IllegalStateException("method " + method.getName() + " not found on alternative " + alternative);
        } catch (InvocationTargetException ite) {
            throw ite.getCause();
        }
    }

    @SuppressWarnings("squid:S00112")
    private Object callMock(InvocationContext ctx, Class<?> javaClass) throws Throwable {
        Object mock = invocationTargetManager.get().mock(javaClass);
        Method method = ctx.getMethod();
        if (!method.getDeclaringClass().isInstance(mock)) {
            // a mock of an interface or a superclass of the bean class
            method = methodOfMock(javaClass, method, mock);
        }
        try {
            return method.invoke(mock, ctx.getParameters());
        } catch (InvocationTargetException ite) {
            throw ite.getCause();
        }
    }

    /**
     * The method of an interface or superclass of the bean class that the mock implements and that matches the called
     * method.
     */
    private static Method methodOfMock(Class<?> beanClass, Method method, Object mock) {
        Deque<Class<?>> types = new ArrayDeque<>();
        types.add(beanClass);
        while (!types.isEmpty()) {
            Class<?> type = types.pop();
            if (type.isInstance(mock)) {
                try {
                    Method candidate = type.getDeclaredMethod(method.getName(), method.getParameterTypes());
                    if (!Modifier.isPrivate(candidate.getModifiers()) && !Modifier.isStatic(candidate.getModifiers())) {
                        candidate.trySetAccessible();
                        return candidate;
                    }
                } catch (NoSuchMethodException e) {
                    // look further up
                }
            }
            if (type.getSuperclass() != null) {
                types.add(type.getSuperclass());
            }
            Collections.addAll(types, type.getInterfaces());
        }
        throw new CdiTestException("Method " + method.getName() + " of bean class " + beanClass.getName() + " was called,"
                                   + " but the mock that replaces the bean, " + mock + ", has no such method. The mock"
                                   + " is of an interface or a superclass of the bean class, and the method is not part"
                                   + " of it. Mock the bean class instead.");
    }
}
