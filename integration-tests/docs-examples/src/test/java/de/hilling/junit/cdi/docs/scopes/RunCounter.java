package de.hilling.junit.cdi.docs.scopes;

import de.hilling.junit.cdi.scope.TestSuiteScoped;

@TestSuiteScoped
public class RunCounter {

    private int count;

    public int increment() {
        return ++count;
    }
}
