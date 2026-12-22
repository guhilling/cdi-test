package de.hilling.junit.cdi.jpa.internal;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import de.hilling.junit.cdi.CdiTestException;
import de.hilling.junit.cdi.CdiTestJunitExtension;

/**
 * cdi-test cannot connect a JTA unit with EclipseLink to the transaction, so it refuses such a unit with a message
 * that says what to do.
 */
@ExtendWith(CdiTestJunitExtension.class)
@DisplayName("A JTA unit with EclipseLink")
class EclipseLinkJtaUnitTest {
    private static final String UNIT = "cdi-test-eclipselink-jta";

    @Test
    @DisplayName("is refused with a clear message")
    void refused() {
        CdiTestException thrown = assertThrows(CdiTestException.class,
                                               () -> PersistenceUnits.getInstance().factory(UNIT));
        assertTrue(thrown.getMessage().contains(UNIT), thrown.getMessage());
        assertTrue(thrown.getMessage().contains("RESOURCE_LOCAL"), thrown.getMessage());
        assertFalse(PersistenceUnits.getInstance().unitNames().contains(UNIT),
                    "a refused unit must not be cleaned in later tests");
    }
}
