package de.hilling.junit.cdi.internal.scope;

import jakarta.enterprise.event.Observes;
import jakarta.enterprise.inject.spi.*;

import de.hilling.junit.cdi.annotations.ActivatableTestImplementation;
import de.hilling.junit.cdi.annotations.BypassTestInterceptor;
import de.hilling.junit.cdi.annotations.GlobalTestImplementation;
import de.hilling.junit.cdi.internal.scope.annotationreplacement.AnnotationReplacementBuilder;
import de.hilling.junit.cdi.internal.scope.context.TestContext;
import de.hilling.junit.cdi.internal.scope.context.TestSuiteContext;
import de.hilling.junit.cdi.internal.util.ReflectionsUtils;

import java.io.Serializable;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;


/**
 * CDI {@link Extension} to enable proxying of (nearly) all method invocations. <p> By
 * default, these are all classes, except: <ul> <li>Anonymous classes.</li> <li>Enums.</li> </ul> To preventing
 * <em>everything</em> from being proxied it is possible to define explicit packages.
 */
@BypassTestInterceptor
public class TestScopeExtension implements Extension, Serializable {

    private static final    long                         serialVersionUID = 1L;
    private static final    Logger                         LOG            = LoggerFactory.getLogger(TestScopeExtension.class);
    private final transient Map<Class<?>, ActivatableTestImplementation> decoratedTypes = new HashMap<>();
    private final transient Set<Class<?>>                                replaceableTypes = new HashSet<>();

    /**
     * Add contexts after bean discovery.
     *
     * @param afterBeanDiscovery AfterBeanDiscovery
     */
    public void afterBeanDiscovery(@Observes AfterBeanDiscovery afterBeanDiscovery) {
        afterBeanDiscovery.addContext(new TestSuiteContext());
        afterBeanDiscovery.addContext(new TestContext());
    }

    /**
     * @param clazz a class.
     * @return the {@link ActivatableTestImplementation} annotation of the class, or null if it has none.
     */
    public ActivatableTestImplementation annotationsFor(Class<?> clazz) {
        return decoratedTypes.get(clazz);
    }

    /**
     * @param clazz a bean class.
     * @return null if the class was marked as {@link Replaceable}, so calls to its beans pass the
     * {@link CallRedirectionInterceptor}; else why not, written to follow "because".
     */
    String whyNotReplaceable(Class<?> clazz) {
        if (replaceableTypes.contains(clazz)) {
            return null;
        }
        if (decoratedTypes.containsKey(clazz)) {
            return "it is a test implementation";
        }
        String reason = ReflectionsUtils.whyNotReplaceable(clazz);
        return reason != null ? reason : "cdi-test did not see the class when the container started";
    }

    /**
     * Use {@link AfterTypeDiscovery} to add Stereotype.
     *
     * @param afterTypeDiscovery type meta information.
     */
    public void afterTypeDiscovery(@Observes AfterTypeDiscovery afterTypeDiscovery) {
        afterTypeDiscovery.getAlternatives().add(GlobalTestImplementation.class);
    }

    public <X> void processAnnotatedTypes(@Observes ProcessAnnotatedType<X> pat) {
        LOG.debug("processing type {}", pat);
        new AnnotationReplacementBuilder<>(pat).invoke();
        AnnotatedType<X> type = pat.getAnnotatedType();
        final Class<X> javaClass = type.getJavaClass();
        if (javaClass.isAnnotationPresent(ActivatableTestImplementation.class)) {
            decoratedTypes.put(pat.getAnnotatedType().getJavaClass(), new ActivatableAlternativeBuilder<>(pat).invoke());
        } else if (ReflectionsUtils.shouldProxyCdiType(javaClass)) {
            pat.configureAnnotatedType().add(Replaceable.Literal.INSTANCE);
            replaceableTypes.add(javaClass);
        }
    }
}