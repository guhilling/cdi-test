package de.hilling.junit.cdi.internal.lifecycle;

import jakarta.enterprise.event.Event;
import jakarta.enterprise.inject.Any;
import jakarta.inject.Inject;

import de.hilling.junit.cdi.annotations.BypassTestInterceptor;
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

    public void notify(final TestState testCaseLifecycle, Object description) {
        lifecycleEvent.select(TestEvent.Literal.of(testCaseLifecycle)).fire(description);
    }
}
