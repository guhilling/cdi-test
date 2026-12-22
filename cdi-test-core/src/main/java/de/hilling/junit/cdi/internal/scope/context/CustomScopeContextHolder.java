package de.hilling.junit.cdi.internal.scope.context;

import jakarta.enterprise.context.spi.Contextual;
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
    private final Map<Contextual<?>, CustomScopeInstance<?>> beans;

    public CustomScopeContextHolder() {
        beans = Collections.synchronizedMap(new HashMap<>());
    }

    @Override
    public Map<Contextual<?>, CustomScopeInstance<?>> getBeans() {
        return beans;
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T> CustomScopeInstance<T> getBean(Contextual<T> bean) {
        return (CustomScopeInstance<T>) beans.get(bean);
    }

    @Override
    public void putBean(CustomScopeInstance<?> customInstance) {
        beans.put(customInstance.getBean(), customInstance);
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
