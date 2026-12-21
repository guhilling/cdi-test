package de.hilling.junit.cdi.jee;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.platform.engine.discovery.DiscoverySelectors.selectClass;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.platform.engine.TestExecutionResult;
import org.junit.platform.testkit.engine.EngineExecutionResults;
import org.junit.platform.testkit.engine.EngineTestKit;

import de.hilling.junit.cdi.CdiTestException;
import de.hilling.junit.cdi.CdiTestJunitExtension;

/**
 * A {@link de.hilling.junit.cdi.jee.jpa.DatabaseCleaner} that throws fails the test; the failure is not swallowed.
 * <p>
 * The test with the failing cleaner runs in its own JUnit run, so its failure can be checked here.
 * </p>
 */
@DisplayName("A failing DatabaseCleaner")
class DatabaseCleanerFailureTest {

    @Test
    @DisplayName("fails the test and keeps the cause")
    void failingCleanerFailsTest() {
        SQLException failure = new SQLException("cleaner fails on purpose");
        EngineExecutionResults results;
        H2DatabaseCleaner.failWith(failure);
        try {
            results = EngineTestKit.engine("junit-jupiter")
                                   .selectors(selectClass(TestWithFailingCleaner.class))
                                   .execute();
        } finally {
            H2DatabaseCleaner.failWith(null);
        }

        results.testEvents().assertStatistics(stats -> stats.started(1).failed(1).succeeded(0));
        Throwable thrown = results.testEvents().failed().stream().findFirst()
                                  .flatMap(event -> event.getPayload(TestExecutionResult.class))
                                  .flatMap(TestExecutionResult::getThrowable)
                                  .orElseThrow();
        assertInstanceOf(CdiTestException.class, thrown);
        assertTrue(causes(thrown).contains(failure), "the exception of the cleaner must be in the cause chain");
    }

    private static List<Throwable> causes(Throwable throwable) {
        List<Throwable> causes = new ArrayList<>();
        for (Throwable t = throwable; t != null && !causes.contains(t); t = t.getCause()) {
            causes.add(t);
        }
        return causes;
    }

    /**
     * Run only by the test above (Surefire skips nested classes).
     */
    @ExtendWith(CdiTestJunitExtension.class)
    static class TestWithFailingCleaner {

        @Test
        void neverReached() {
            // the cleaner fails before the test method runs
        }
    }
}
