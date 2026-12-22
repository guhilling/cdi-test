package de.hilling.junit.cdi.jpa;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.platform.engine.discovery.DiscoverySelectors.selectClass;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.platform.engine.TestExecutionResult;
import org.junit.platform.testkit.engine.EngineExecutionResults;
import org.junit.platform.testkit.engine.EngineTestKit;

import de.hilling.junit.cdi.CdiTestException;
import de.hilling.junit.cdi.CdiTestJunitExtension;

/**
 * A {@link DatabaseCleaner} that fails on a JTA unit with a JDBC URL leaves nothing behind of its work.
 * <p>
 * Outside of a transaction the connection of such a unit is in auto-commit mode; cdi-test switches auto-commit off for
 * the cleaner. When the cleaner fails, its uncommitted work must be rolled back: switching auto-commit on again would
 * commit it otherwise. The cleaner here deletes the rows of the database of {@code cdi-test-second-jta}, which only
 * this unit uses, and fails before it commits. The tests run in their own JUnit runs; rows are counted with plain
 * JDBC.
 * </p>
 */
@DisplayName("A DatabaseCleaner failing on a JTA unit")
class JtaUnitCleanerFailureTest {
    private static final String UNIT = "cdi-test-second-jta";
    private static final String URL  = "jdbc:h2:mem:test-second-jta";

    @AfterEach
    void cleanAgain() {
        H2DatabaseCleaner.failBeforeCommitOn(null);
    }

    @Test
    @DisplayName("rolls back its deletes and fails the test naming the unit")
    void rollsBackAndFails() throws SQLException {
        run(StoreCompanyTest.class).testEvents().assertStatistics(stats -> stats.started(1).succeeded(1));
        assertEquals(1, TableRows.count(URL, "CompanyEntity"), "the company of the first run must be stored");

        H2DatabaseCleaner.failBeforeCommitOn(URL);
        EngineExecutionResults results = run(TestWithFailingCleaner.class);

        results.testEvents().assertStatistics(stats -> stats.started(1).failed(1).succeeded(0));
        Throwable thrown = results.testEvents().failed().stream().findFirst()
                                  .flatMap(event -> event.getPayload(TestExecutionResult.class))
                                  .flatMap(TestExecutionResult::getThrowable)
                                  .orElseThrow();
        assertInstanceOf(CdiTestException.class, thrown);
        assertTrue(thrown.getMessage().contains(UNIT), "the message names the unit: " + thrown.getMessage());
        assertTrue(causes(thrown).stream().anyMatch(cause -> cause instanceof SQLException
                                                            && cause.getMessage().startsWith("cleaner fails")),
                   "the failure of the cleaner must be in the cause chain: " + causes(thrown));
        assertEquals(1, TableRows.count(URL, "CompanyEntity"),
                     "the delete of the failed cleaner must be rolled back, not committed");
    }

    private static List<Throwable> causes(Throwable throwable) {
        List<Throwable> causes = new ArrayList<>();
        for (Throwable t = throwable; t != null && !causes.contains(t); t = t.getCause()) {
            causes.add(t);
        }
        return causes;
    }

    private static EngineExecutionResults run(Class<?> testClass) {
        return EngineTestKit.engine("junit-jupiter").selectors(selectClass(testClass)).execute();
    }

    /**
     * Run only by the test above (Surefire skips nested classes).
     */
    @ExtendWith(CdiTestJunitExtension.class)
    static class StoreCompanyTest {

        @PersistenceContext(unitName = UNIT)
        private EntityManager entityManager;

        @Test
        void storeCompany() {
            entityManager.persist(new CompanyEntity());
        }
    }

    /**
     * Run only by the test above.
     */
    @ExtendWith(CdiTestJunitExtension.class)
    static class TestWithFailingCleaner {

        @Test
        void neverReached() {
            // the cleaner fails before the test method runs
        }
    }
}
