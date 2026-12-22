package de.hilling.junit.cdi.internal.scope.context;

import jakarta.enterprise.context.spi.Contextual;

import java.util.Map;

/**
 * Store for the instances of the beans of one of cdi-test's own scopes, one instance per bean.
 * <p>
 * Internal: cdi-test uses only its own implementation, {@link CustomScopeContextHolder}. There is no way to plug in
 * another one.
 * </p>
 */
public interface ScopeContextHolder {
    /**
     * Store bean
     *
     * @param customInstance container for bean, context and instance
     */
    void putBean(CustomScopeInstance<?> customInstance);

    /**
     * Receive all instantiated beans of the specific context.
     *
     * @return a map of all beans of the specific context
     */
    Map<Contextual<?>, CustomScopeInstance<?>> getBeans();

    /**
     * Receive one bean of the specific context.
     *
     * @param bean the bean
     * @param <T>  the type of the bean
     * @return the container (@see CustomScopeInstance) for the bean, or null if there is no instance yet
     */
    <T> CustomScopeInstance<T> getBean(Contextual<T> bean);

    /**
     * Clear the cache and call destroy on every bean.
     */
    void clear();
}
