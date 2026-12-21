package de.hilling.junit.cdi.setup;

/**
 * A bean that cannot be replaced by a mock, because it has no public constructor without parameters.
 */
public class NoPublicConstructorBean {

    protected NoPublicConstructorBean() {
    }

    public String name() {
        return "real";
    }
}
