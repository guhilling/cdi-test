package de.hilling.junit.cdi.setup;

/**
 * Has one bean, {@link FinalBean}, which cannot be replaced by a mock.
 */
public interface Labelled {

    String name();
}
