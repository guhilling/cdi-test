package de.hilling.junit.cdi.setup;

/**
 * A final class that no bean injects. Mocking it is fine.
 */
public final class UnusedFinalValue {

    public String value() {
        return "real";
    }
}
