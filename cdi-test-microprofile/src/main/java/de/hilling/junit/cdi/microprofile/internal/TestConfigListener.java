package de.hilling.junit.cdi.microprofile.internal;

import java.lang.reflect.AnnotatedElement;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.Map;

import jakarta.enterprise.event.Observes;

import org.junit.jupiter.api.extension.ExtensionContext;

import de.hilling.junit.cdi.annotations.BypassTestInterceptor;
import de.hilling.junit.cdi.lifecycle.TestEvent;
import de.hilling.junit.cdi.microprofile.ConfigPropertyValue;
import de.hilling.junit.cdi.scope.TestState;
import de.hilling.junit.cdi.scope.TestSuiteScoped;

/**
 * Puts the values of {@link ConfigPropertyValue} into the {@link TestConfigSource} when a test starts, and removes
 * them when it has finished.
 */
@TestSuiteScoped
@BypassTestInterceptor
public class TestConfigListener {

    /**
     * Before the contexts are started and the test instances are injected.
     */
    void starting(@Observes @TestEvent(TestState.STARTING) ExtensionContext context) {
        TestConfigSource.setValues(valuesOf(context));
    }

    /**
     * After the beans of the test are destroyed, so {@code @PreDestroy} methods still see the values of the test.
     */
    void finished(@Observes @TestEvent(TestState.FINISHED) ExtensionContext context) {
        TestConfigSource.clear();
    }

    /**
     * The values for a test. They come from the test instances, outermost first for a {@code @Nested} test; for each
     * instance from its superclasses first, then its own class; and last from the test method. A later value wins.
     */
    static Map<String, String> valuesOf(ExtensionContext context) {
        Map<String, String> values = new HashMap<>();
        for (Object instance : context.getRequiredTestInstances().getAllInstances()) {
            for (Class<?> type : superclassesFirst(instance.getClass())) {
                put(values, type);
            }
        }
        context.getTestMethod().ifPresent(method -> put(values, method));
        return values;
    }

    private static Deque<Class<?>> superclassesFirst(Class<?> type) {
        Deque<Class<?>> types = new ArrayDeque<>();
        for (Class<?> current = type; current != null && current != Object.class; current = current.getSuperclass()) {
            types.addFirst(current);
        }
        return types;
    }

    private static void put(Map<String, String> values, AnnotatedElement element) {
        for (ConfigPropertyValue value : element.getDeclaredAnnotationsByType(ConfigPropertyValue.class)) {
            values.put(value.name(), value.value());
        }
    }
}
