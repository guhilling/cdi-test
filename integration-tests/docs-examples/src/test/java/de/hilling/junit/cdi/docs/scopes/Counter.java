package de.hilling.junit.cdi.docs.scopes;

import jakarta.enterprise.context.ApplicationScoped;

@ApplicationScoped
public class Counter {

    private int count;

    public int increment() {
        return ++count;
    }
}
