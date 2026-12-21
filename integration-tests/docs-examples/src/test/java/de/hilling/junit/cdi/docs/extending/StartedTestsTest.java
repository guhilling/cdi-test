package de.hilling.junit.cdi.docs.extending;

import static org.junit.jupiter.api.Assertions.assertTrue;

import de.hilling.junit.cdi.CdiTestJunitExtension;
import jakarta.inject.Inject;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

@ExtendWith(CdiTestJunitExtension.class)
class StartedTestsTest {

    @Inject
    private StartedTests startedTests;

    @Test
    void thisTestIsRecorded() {
        assertTrue(startedTests.getNames().contains("thisTestIsRecorded()"));
    }
}
