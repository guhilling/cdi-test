package de.hilling.junit.cdi.docs.mocks;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.time.LocalDate;

import de.hilling.junit.cdi.CdiTestJunitExtension;
import jakarta.inject.Inject;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

/**
 * {@link FixedToday} replaces {@link Today} in every test; a mock of {@link FixedToday} replaces it in one test.
 */
@ExtendWith(CdiTestJunitExtension.class)
class FixedTodayTest {

    @Inject
    private Today today;

    @Test
    void globalTestImplementationIsUsed() {
        assertEquals(LocalDate.of(2026, 1, 1), today.date());
    }

    @Test
    void mockOfTheGlobalTestImplementationIsUsed() {
        FixedToday mock = mock(FixedToday.class);
        when(mock.date()).thenReturn(LocalDate.of(2000, 1, 1));

        assertEquals(LocalDate.of(2000, 1, 1), today.date());
    }
}
