package de.hilling.junit.cdi.docs.mocks;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;

import de.hilling.junit.cdi.CdiTestJunitExtension;
import jakarta.inject.Inject;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

// tag::class[]
@ExtendWith(CdiTestJunitExtension.class)
@ExtendWith(MockitoExtension.class)
class InterfaceMockTest {

    @Mock
    private ExchangeRates rates;

    @Inject
    private PriceCalculator calculator;

    @Test
    void mockReplacesTheBeanBehindTheInterface() {
        when(rates.rate("USD")).thenReturn(0.5);

        assertEquals(5.0, calculator.inEuro(10.0, "USD"));
    }
}
// end::class[]
