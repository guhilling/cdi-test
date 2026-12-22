package de.hilling.junit.cdi.setup;

/**
 * A bean that cannot be replaced by a mock, because the class is final. It is the only bean of {@link Labelled}.
 */
public final class FinalBean implements Labelled {

    @Override
    public String name() {
        return "real";
    }
}
