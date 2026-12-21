package de.hilling.junit.cdi.docs.scopes;

import de.hilling.junit.cdi.scope.TestScoped;

@TestScoped
public class TestCounter {

    private int count;

    public int increment() {
        return ++count;
    }
}
