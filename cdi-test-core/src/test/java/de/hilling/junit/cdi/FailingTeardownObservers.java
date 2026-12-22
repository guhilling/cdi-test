package de.hilling.junit.cdi;

import jakarta.annotation.Priority;
import jakarta.enterprise.event.Observes;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

import org.junit.jupiter.api.extension.ExtensionContext;

import de.hilling.junit.cdi.annotations.BypassTestInterceptor;
import de.hilling.junit.cdi.lifecycle.TestEvent;
import de.hilling.junit.cdi.scope.TestState;
import de.hilling.junit.cdi.scope.TestSuiteScoped;

/**
 * Observers that throw for some tests of {@link FailingTeardownTest.Scenario}. They do nothing in other tests. The
 * throwing observers have a low priority value, so they are notified before the observers of cdi-test itself.
 */
@BypassTestInterceptor
@TestSuiteScoped
public class FailingTeardownObservers {
    static final String FINISHING_MESSAGE = "simulated failure in a FINISHING observer";
    static final String FINISHED_MESSAGE  = "simulated failure in a FINISHED observer";
    static final String STARTED_MESSAGE   = "simulated failure in a STARTED observer";

    static final List<String> FINISHED_TESTS = new CopyOnWriteArrayList<>();

    protected void failStarted(@Observes @Priority(1) @TestEvent(TestState.STARTED) ExtensionContext context) {
        if (isScenarioTest(context, "failingStart")) {
            throw new IllegalStateException(STARTED_MESSAGE);
        }
    }

    protected void failFinishing(@Observes @Priority(1) @TestEvent(TestState.FINISHING) ExtensionContext context) {
        if (isScenarioTest(context, "failingFinish")) {
            throw new IllegalStateException(FINISHING_MESSAGE);
        }
    }

    protected void failFinished(@Observes @Priority(1) @TestEvent(TestState.FINISHED) ExtensionContext context) {
        if (isScenarioTest(context, "failingFinish")) {
            throw new IllegalStateException(FINISHED_MESSAGE);
        }
    }

    protected void recordFinished(@Observes @Priority(10000) @TestEvent(TestState.FINISHED) ExtensionContext context) {
        if (context.getRequiredTestClass() == FailingTeardownTest.Scenario.class) {
            FINISHED_TESTS.add(context.getRequiredTestMethod().getName());
        }
    }

    private static boolean isScenarioTest(ExtensionContext context, String method) {
        return context.getRequiredTestClass() == FailingTeardownTest.Scenario.class
               && context.getRequiredTestMethod().getName().equals(method);
    }
}
