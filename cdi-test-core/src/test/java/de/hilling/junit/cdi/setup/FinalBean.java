package de.hilling.junit.cdi.setup;

/**
 * A bean that cannot be replaced by a mock, because the class is final.
 */
public final class FinalBean {

    public String name() {
        return "real";
    }
}
