package de.hilling.junit.cdi.docs.mocks;

import jakarta.enterprise.context.ApplicationScoped;

@ApplicationScoped
public class LiveExchangeRates implements ExchangeRates {

    @Override
    public double rate(String currency) {
        throw new IllegalStateException("needs the network");
    }
}
