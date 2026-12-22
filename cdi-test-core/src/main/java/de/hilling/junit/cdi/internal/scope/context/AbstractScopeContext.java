package de.hilling.junit.cdi.internal.scope.context;

import jakarta.enterprise.context.spi.Context;
import jakarta.enterprise.context.spi.Contextual;
import jakarta.enterprise.context.spi.CreationalContext;
import jakarta.enterprise.inject.spi.Bean;

import java.io.Serializable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Base implementation for custom scopes. It keeps one instance per bean ({@link Contextual}), so two producers in one
 * class get an instance each.
 */
public abstract class AbstractScopeContext implements Context, Serializable {
    private static final long serialVersionUID = 1L;

    private static final Logger LOG = LoggerFactory.getLogger(AbstractScopeContext.class);

    @Override
    public <T> T get(final Contextual<T> contextual) {
        CustomScopeInstance<T> scopeInstance = getScopeContextHolder().getBean(contextual);
        return scopeInstance == null ? null : scopeInstance.getInstance();
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T> T get(final Contextual<T> contextual, final CreationalContext<T> creationalContext) {
        CustomScopeInstance<T> scopeInstance = getScopeContextHolder().getBean(contextual);
        if (scopeInstance != null) {
            return scopeInstance.getInstance();
        }
        return createNewInstance(creationalContext, (Bean<T>) contextual);
    }

    private <T> T createNewInstance(final CreationalContext<T> creationalContext, Bean<T> bean) {
        LOG.debug("creating new bean {}", bean);
        T instance = bean.create(creationalContext);
        getScopeContextHolder().putBean(new CustomScopeInstance<>(bean, creationalContext, instance));
        return instance;
    }

    @Override
    public boolean isActive() {
        return true;
    }

    protected abstract ScopeContextHolder getScopeContextHolder();

}