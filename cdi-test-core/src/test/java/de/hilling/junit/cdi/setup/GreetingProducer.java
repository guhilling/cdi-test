package de.hilling.junit.cdi.setup;

import jakarta.enterprise.inject.Produces;

/**
 * Produces {@link ProducedGreeting}. A produced bean cannot be replaced by a mock.
 */
public class GreetingProducer {

    @Produces
    public ProducedGreeting greeting() {
        return new ProducedGreeting("real");
    }
}
