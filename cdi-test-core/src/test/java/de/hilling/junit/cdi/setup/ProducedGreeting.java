package de.hilling.junit.cdi.setup;

/**
 * Comes only from {@link GreetingProducer}; it is no bean of its own, because it has no constructor without
 * parameters.
 */
public class ProducedGreeting {

    private final String text;

    public ProducedGreeting(String text) {
        this.text = text;
    }

    public String text() {
        return text;
    }
}
