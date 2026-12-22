package de.hilling.junit.cdi.docs.mocks;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

@ApplicationScoped
public class PriceCalculator {

    @Inject
    private ExchangeRates rates;

    public double inEuro(double amount, String currency) {
        return amount * rates.rate(currency);
    }
}
