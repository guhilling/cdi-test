package de.hilling.junit.cdi.docs.mocks;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.platform.engine.discovery.DiscoverySelectors.selectClass;

import java.util.List;

import de.hilling.junit.cdi.CdiTestException;
import de.hilling.junit.cdi.CdiTestJunitExtension;
import de.hilling.junit.cdi.InvocationTargetManager;
import de.hilling.junit.cdi.docs.limits.Greeting;
import jakarta.inject.Inject;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.platform.testkit.engine.EngineTestKit;
import org.junit.platform.testkit.engine.Event;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/**
 * Statements of doc/mocks.md and doc/limits.md: a mock in a field, or given to {@code addMock}, that cannot replace
 * a bean fails the test with a {@link CdiTestException}. Each nested class is a test with one such mistake; it is run
 * with the JUnit test kit, not by the build itself.
 */
class ReportedMistakesTest {

    @Test
    void mockOfAProducedBeanInAFieldIsReported() {
        assertReported(MockOfAProducedBeanInAField.class, "comes from a producer");
    }

    @Test
    void addMockOfATypeWithoutBeanIsReported() {
        assertReported(AddMockOfATypeWithoutBean.class, "there is no bean of type");
    }

    private static void assertReported(Class<?> testClass, String messagePart) {
        List<Throwable> failures = EngineTestKit.engine("junit-jupiter")
                                                .selectors(selectClass(testClass))
                                                .execute()
                                                .testEvents()
                                                .failed()
                                                .stream()
                                                .map(ReportedMistakesTest::failure)
                                                .toList();
        assertEquals(1, failures.size(), "failures: " + failures);
        assertInstanceOf(CdiTestException.class, failures.get(0));
        assertTrue(failures.get(0).getMessage().contains(messagePart), failures.get(0).getMessage());
    }

    private static Throwable failure(Event event) {
        return event.getPayload(org.junit.platform.engine.TestExecutionResult.class)
                    .flatMap(org.junit.platform.engine.TestExecutionResult::getThrowable)
                    .orElseThrow();
    }

    @ExtendWith(CdiTestJunitExtension.class)
    @ExtendWith(MockitoExtension.class)
    static class MockOfAProducedBeanInAField {

        @Mock
        private Greeting greeting;

        @Test
        void test() {
            // never reached
        }
    }

    @ExtendWith(CdiTestJunitExtension.class)
    static class AddMockOfATypeWithoutBean {

        @Inject
        private InvocationTargetManager invocationTargetManager;

        @Test
        void test() {
            invocationTargetManager.addMock(Runnable.class, () -> { });
        }
    }
}
