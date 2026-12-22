package de.hilling.junit.cdi.internal.lifecycle;

import jakarta.enterprise.event.Event;
import jakarta.enterprise.inject.Any;
import jakarta.enterprise.inject.spi.BeanManager;
import jakarta.enterprise.inject.spi.ObserverMethod;
import jakarta.inject.Inject;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import de.hilling.junit.cdi.annotations.BypassTestInterceptor;
import de.hilling.junit.cdi.internal.util.CleanUp;
import de.hilling.junit.cdi.lifecycle.TestEvent;
import de.hilling.junit.cdi.scope.TestState;
import de.hilling.junit.cdi.scope.TestSuiteScoped;


/**
 * Used for notifications for the test and injection phases.
 *
 * @see TestState
 */
@BypassTestInterceptor
@TestSuiteScoped
public class LifecycleNotifier {

    @Inject
    @Any
    private Event<Object> lifecycleEvent;

    @Inject
    private BeanManager beanManager;

    /**
     * Fire the event. If an observer throws, the observers after it are not notified.
     *
     * @param testCaseLifecycle the state.
     * @param description       the event.
     */
    public void notify(final TestState testCaseLifecycle, Object description) {
        lifecycleEvent.select(TestEvent.Literal.of(testCaseLifecycle)).fire(description);
    }

    /**
     * Notify every synchronous observer of the event, in the order of their priority, also when one of them throws.
     * Used at the end of a test, so that every observer can clean up.
     *
     * @param testCaseLifecycle the state.
     * @param description       the event.
     * @param cleanUp           receives the exceptions of the observers.
     */
    public void notifyEach(final TestState testCaseLifecycle, Object description, CleanUp cleanUp) {
        List<ObserverMethod<? super Object>> observers = new ArrayList<>(
                beanManager.resolveObserverMethods(description, TestEvent.Literal.of(testCaseLifecycle)));
        observers.sort(Comparator.comparingInt(ObserverMethod::getPriority));
        for (ObserverMethod<? super Object> observer : observers) {
            if (!observer.isAsync()) {
                cleanUp.run(() -> observer.notify(description));
            }
        }
    }
}
