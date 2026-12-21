package de.hilling.junit.cdi.docs.limits;

import jakarta.enterprise.inject.Vetoed;

/**
 * Only produced by {@link GreetingProducer}, never created by the container from its class.
 */
@Vetoed
public class Greeting {

    public String text() {
        return "hello";
    }
}
