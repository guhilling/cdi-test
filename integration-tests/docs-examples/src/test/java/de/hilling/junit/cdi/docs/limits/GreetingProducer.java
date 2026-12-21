package de.hilling.junit.cdi.docs.limits;

import jakarta.enterprise.context.Dependent;
import jakarta.enterprise.inject.Produces;

@Dependent
public class GreetingProducer {

    @Produces
    Greeting greeting() {
        return new Greeting();
    }
}
