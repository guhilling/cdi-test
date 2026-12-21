package de.hilling.junit.cdi.jpa;

import jakarta.inject.Inject;
import jakarta.transaction.Transactional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.platform.engine.discovery.DiscoverySelectors.selectClass;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.platform.testkit.engine.EngineExecutionResults;
import org.junit.platform.testkit.engine.EngineTestKit;

import de.hilling.junit.cdi.CdiTestJunitExtension;

/**
 * {@code rollbackOn} and {@code dontRollbackOn} of {@link Transactional} on a test are not read: the transaction of
 * the test is committed when the test ends, also if the test fails, unless it is marked rollback-only.
 * <p>
 * The failing test runs in its own JUnit run, so its failure can be checked here.
 * </p>
 */
@DisplayName("rollbackOn on a test")
class RollbackOnIgnoredTest {

    @Test
    @DisplayName("is ignored: the transaction of a failing test is committed")
    void failingTestIsCommitted() throws Exception {
        EngineExecutionResults results = EngineTestKit.engine("junit-jupiter")
                                                      .selectors(selectClass(FailingTest.class))
                                                      .execute();

        results.testEvents().assertStatistics(stats -> stats.started(1).failed(1).succeeded(0));
        assertEquals(1, UserTable.countRows(), "the user stored by the failing test must be committed");
    }

    /**
     * Run only by the test above (Surefire skips nested classes).
     */
    @ExtendWith(CdiTestJunitExtension.class)
    static class FailingTest {

        @Inject
        private UserService userService;

        @Test
        @Transactional(value = Transactional.TxType.REQUIRES_NEW, rollbackOn = IllegalStateException.class)
        void storeAndFail() {
            userService.storeUser(new UserEntity());
            throw new IllegalStateException("fails on purpose");
        }
    }
}
