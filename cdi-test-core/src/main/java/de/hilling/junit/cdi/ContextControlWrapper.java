package de.hilling.junit.cdi;

import jakarta.enterprise.context.spi.CreationalContext;
import jakarta.enterprise.inject.spi.InjectionPoint;
import jakarta.enterprise.inject.spi.InjectionTarget;
import jakarta.enterprise.inject.spi.Bean;


import java.lang.annotation.Annotation;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.jboss.weld.bean.AbstractClassBean;
import org.jboss.weld.construction.api.WeldCreationalContext;
import org.jboss.weld.environment.se.Weld;
import org.jboss.weld.environment.se.WeldContainer;
import org.jboss.weld.manager.api.WeldManager;

import de.hilling.junit.cdi.annotations.BypassTestInterceptor;
import de.hilling.junit.cdi.internal.ContextControl;

/**
 * Singleton for booting the container and starting and stopping the standard CDI contexts.
 */
@BypassTestInterceptor
public class ContextControlWrapper {
    private static final Logger LOG = LoggerFactory.getLogger(ContextControlWrapper.class);

    private static final ContextControlWrapper INSTANCE = new ContextControlWrapper();
    private final Weld           weld;
    private final WeldManager    weldManager;
    private final ContextControl contextControl;

    /**
     * Returns the singleton.
     * The first invocation of this method will boot the container, if it's not already running.
     *
     * @return the single instance of this class
     */
    public static ContextControlWrapper getInstance() {
        return INSTANCE;
    }

    private ContextControlWrapper() {
        weld = new Weld();
        LOG.info("booting cdi container");
        long start = System.currentTimeMillis();
        WeldContainer weldContainer = weld.initialize();
        long end = System.currentTimeMillis();
        LOG.info("booting cdi container finished in {} ms", end - start);
        if(!weldContainer.isRunning()) {
            throw new CdiTestException("couldn't start weld");
        }
        weldManager = (WeldManager) weldContainer.getBeanManager();
        contextControl = getContextualReference(ContextControl.class);
    }

    @SuppressWarnings({ "unchecked" })
    public <T> T getContextualReference(Class<T> beanType, Annotation ... qualifiers) {
        Bean<T> bean = resolveBean(beanType, qualifiers);
        WeldCreationalContext<T> creationalContext = weldManager.createCreationalContext(null);
        return (T) weldManager.getReference(bean, beanType, creationalContext);
    }

    @SuppressWarnings({ "unchecked" })
    private <T> Bean<T> resolveBean(Class<T> beanType, Annotation[] qualifiers) {
        Set<Bean<?>> beans = weldManager.getBeans(beanType, qualifiers);
        return (Bean<T>) weldManager.resolve(beans);
    }

    /**
     * Let the container inject into an instance it did not create.
     * <p>
     * If the class of the instance is a bean, the injection target of that bean is used, so everything the container
     * knows about the class applies (qualifiers, injection points, changes made by extensions). Otherwise, for example
     * for an inner class, the instance is injected as a non-contextual object.
     * </p>
     *
     * @param instance the object to inject into.
     * @param <T>      its type.
     * @return the context that holds the dependent objects created for the instance. Release it when the instance
     *         is no longer used.
     */
    @SuppressWarnings({ "unchecked" })
    public <T> CreationalContext<T> inject(T instance) {
        Class<T> type = (Class<T>) instance.getClass();
        Bean<T> bean = classBean(type);
        CreationalContext<T> creationalContext = weldManager.createCreationalContext(bean);
        injectionTarget(type, bean).inject(instance, creationalContext);
        return creationalContext;
    }

    /**
     * The injection points that {@link #inject(Object)} fills for an instance of the given class.
     *
     * @param type class of the instance.
     * @return its injection points.
     */
    public <T> Set<InjectionPoint> getInjectionPoints(Class<T> type) {
        return injectionTarget(type, classBean(type)).getInjectionPoints();
    }

    private <T> Bean<T> classBean(Class<T> type) {
        Bean<T> bean = resolveBean(type, new Annotation[0]);
        return bean instanceof AbstractClassBean ? bean : null;
    }

    @SuppressWarnings({ "unchecked" })
    private <T> InjectionTarget<T> injectionTarget(Class<T> type, Bean<T> classBean) {
        if (classBean != null) {
            return ((AbstractClassBean<T>) classBean).getProducer();
        } else {
            return weldManager.getInjectionTargetFactory(weldManager.createAnnotatedType(type))
                              .createInjectionTarget(null);
        }
    }

    public void startContexts() {
        contextControl.startContexts();
    }

    public void stopContexts() {
        contextControl.stopContexts();
    }
}
