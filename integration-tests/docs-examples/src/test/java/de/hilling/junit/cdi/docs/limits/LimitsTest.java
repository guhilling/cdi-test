package de.hilling.junit.cdi.docs.limits;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.stream.Stream;

import de.hilling.junit.cdi.CdiTestJunitExtension;
import de.hilling.junit.cdi.docs.mocks.ExchangeRates;
import de.hilling.junit.cdi.docs.mocks.PriceCalculator;
import de.hilling.junit.cdi.docs.scopes.TestCounter;
import jakarta.inject.Inject;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestFactory;
import org.junit.jupiter.api.extension.ExtendWith;

/**
 * Statements of doc/limits.md.
 */
@ExtendWith(CdiTestJunitExtension.class)
class LimitsTest {

    @Inject
    private Greeting greeting;

    @Inject
    private TestCounter testCounter;

    @Inject
    private PriceCalculator calculator;

    @Test
    void mockOfAProducedBeanInTheTestMethodHasNoEffect() {
        Greeting mock = mock(Greeting.class);
        when(mock.text()).thenReturn("mock");

        assertEquals("hello", greeting.text());
    }

    @Test
    void mockOfAnInterfaceInTheTestMethodHasNoEffect() {
        ExchangeRates rates = mock(ExchangeRates.class);
        when(rates.rate("USD")).thenReturn(0.5);

        assertThrows(IllegalStateException.class, () -> calculator.inEuro(10.0, "USD"));
    }

    @TestFactory
    Stream<DynamicTest> dynamicTestsShareOneTest() {
        return Stream.of(DynamicTest.dynamicTest("first", () -> assertEquals(1, testCounter.increment())),
                         DynamicTest.dynamicTest("second", () -> assertEquals(2, testCounter.increment())));
    }
}
