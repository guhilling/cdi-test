package de.hilling.junit.cdi.internal.scope.context;

import jakarta.enterprise.inject.spi.Bean;

import de.hilling.junit.cdi.annotations.BypassTestInterceptor;
import de.hilling.junit.cdi.internal.util.CleanUp;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Store for beans in custom scopes.
 */
@BypassTestInterceptor
public class CustomScopeContextHolder implements ScopeContextHolder {
    private final Map<Class<?>, CustomScopeInstance<?>> beans;

    public CustomScopeContextHolder() {
        beans = Collections.synchronizedMap(new HashMap<>());
    }

    @Override
    public Map<Class<?>, CustomScopeInstance<?>> getBeans() {
        return beans;
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T> CustomScopeInstance<T> getBean(Class<T> type) {
        return (CustomScopeInstance<T>) beans.get(type);
    }

    @Override
    public void putBean(CustomScopeInstance<?> customInstance) {
        beans.put(customInstance.getBean()
                                .getBeanClass(), customInstance);
    }

    @Override
    public void clear() {
        CleanUp cleanUp = new CleanUp();
        List<CustomScopeInstance<?>> instances;
        synchronized (beans) {
            instances = new ArrayList<>(beans.values());
        }
        for (CustomScopeInstance<?> scopeInstance : instances) {
            cleanUp.run(() -> destroy(scopeInstance));
        }
        beans.clear();
        cleanUp.rethrow();
    }

    private <T> void destroy(CustomScopeInstance<T> scopeInstance) {
        Bean<T> bean = scopeInstance.getBean();
        bean.destroy(scopeInstance.getInstance(), scopeInstance.getCtx());
    }

}
