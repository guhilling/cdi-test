package de.hilling.junit.cdi.internal.scope.context;

import jakarta.enterprise.context.spi.CreationalContext;
import jakarta.enterprise.inject.spi.Bean;

import de.hilling.junit.cdi.annotations.BypassTestInterceptor;

/**
 * Generate an instance of custom scope.
 * @param <T> scope type.
 */
@BypassTestInterceptor
public final class CustomScopeInstance<T> {
    private final Bean<T> bean;
    private final CreationalContext<T> ctx;
    private final T instance;

    /**
     * Create the container for one bean instance.
     * @param bean the bean.
     * @param ctx the context the instance was created in.
     * @param instance the instance.
     */
    public CustomScopeInstance(Bean<T> bean, CreationalContext<T> ctx, T instance) {
        this.bean = bean;
        this.ctx = ctx;
        this.instance = instance;
    }

    /**
     * @return the bean.
     */
    public Bean<T> getBean() {
        return bean;
    }

    /**
     * @return the context the instance was created in.
     */
    public CreationalContext<T> getCtx() {
        return ctx;
    }

    /**
     * @return the instance.
     */
    public T getInstance() {
        return instance;
    }
}
