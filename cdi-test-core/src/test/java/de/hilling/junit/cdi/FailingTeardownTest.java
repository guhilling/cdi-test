package de.hilling.junit.cdi;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.platform.engine.discovery.DiscoverySelectors.selectClass;

import jakarta.inject.Inject;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.platform.engine.TestExecutionResult;
import org.junit.platform.testkit.engine.EngineTestKit;
import org.mockito.Mockito;

import de.hilling.junit.cdi.service.BackendService;
import de.hilling.junit.cdi.service.SampleService;
import de.hilling.junit.cdi.scopedbeans.RequestScopedBean;
import de.hilling.junit.cdi.scopedbeans.TestScopedBean;

/**
 * A failing step at the start or the end of a test must not leave state behind for the next test. The scenario runs
 * with the JUnit test kit, because some of its tests fail on purpose ({@link FailingTeardownObservers}).
 */
class FailingTeardownTest {

    private static Map<String, TestExecutionResult> results;

    private static Map<String, TestExecutionResult> runScenario() {
        if (results == null) {
            FailingTeardownObservers.FINISHED_TESTS.clear();
            results = EngineTestKit.engine("junit-jupiter")
                                   .selectors(selectClass(Scenario.class))
                                   .execute()
                                   .testEvents()
                                   .finished()
                                   .stream()
                                   .collect(Collectors.toMap(e -> e.getTestDescriptor().getDisplayName(),
                                                             e -> e.getRequiredPayload(TestExecutionResult.class)));
        }
        return results;
    }

    @Test
    void failingFinishingObserverFailsTheTestWithTheFirstException() {
        Throwable failure = runScenario().get("failingFinish()").getThrowable().orElseThrow();
        assertEquals(FailingTeardownObservers.FINISHING_MESSAGE, failure.getMessage());
        List<String> suppressed = Arrays.stream(failure.getSuppressed())
                                        .map(Throwable::getMessage)
                                        .collect(Collectors.toList());
        assertTrue(suppressed.contains(FailingTeardownObservers.FINISHED_MESSAGE),
                   "the later exception is attached as suppressed: " + suppressed);
    }

    @Test
    void otherFinishedObserversRunAfterAFailingFinishingObserver() {
        runScenario();
        assertTrue(FailingTeardownObservers.FINISHED_TESTS.contains("failingFinish"),
                   "FINISHED observers notified for: " + FailingTeardownObservers.FINISHED_TESTS);
    }

    @Test
    void nextTestStartsCleanAfterAFailingFinishingObserver() {
        assertSuccessful("afterFailingFinish()");
    }

    @Test
    void failingStartedObserverFailsTheTest() {
        Throwable failure = runScenario().get("failingStart()").getThrowable().orElseThrow();
        assertEquals(FailingTeardownObservers.STARTED_MESSAGE, failure.getMessage());
    }

    @Test
    void nextTestStartsCleanAfterAFailingStartedObserver() {
        assertSuccessful("afterFailingStart()");
    }

    private static void assertSuccessful(String test) {
        TestExecutionResult result = runScenario().get(test);
        assertEquals(TestExecutionResult.Status.SUCCESSFUL, result.getStatus(),
                     () -> test + " did not start clean: " + result.getThrowable()
                                                                    .map(Throwable::getMessage)
                                                                    .orElse(""));
    }

    @ExtendWith(CdiTestJunitExtension.class)
    @TestMethodOrder(MethodOrderer.OrderAnnotation.class)
    static class Scenario {

        private static UUID requestBeanOfFirst;
        private static UUID testScopedBeanOfFirst;

        @Inject
        private RequestScopedBean requestScopedBean;
        @Inject
        private TestScopedBean testScopedBean;
        @Inject
        private SampleService sampleService;
        @Inject
        private InvocationTargetManager invocationTargetManager;

        @Test
        @Order(1)
        void failingFinish() {
            requestBeanOfFirst = requestScopedBean.getUuid();
            testScopedBeanOfFirst = testScopedBean.getUuid();
            Mockito.mock(BackendService.class);
            assertTrue(invocationTargetManager.isMockEnabled(BackendService.class));
        }

        @Test
        @Order(2)
        void afterFailingFinish() {
            assertClean();
        }

        @Test
        @Order(3)
        void failingStart() {
            // not reached
        }

        @Test
        @Order(4)
        void afterFailingStart() {
            assertClean();
        }

        private void assertClean() {
            assertAll(() -> assertNotEquals(requestBeanOfFirst, requestScopedBean.getUuid(),
                                            "request scoped bean of the first test"),
                      () -> assertNotEquals(testScopedBeanOfFirst, testScopedBean.getUuid(),
                                            "@TestScoped bean of the first test"),
                      () -> assertFalse(invocationTargetManager.isMockEnabled(BackendService.class),
                                        "mock of the first test"));
        }
    }
}
