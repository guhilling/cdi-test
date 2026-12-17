package de.hilling.junit.cdi.testinstance;

import jakarta.annotation.PreDestroy;
import jakarta.enterprise.context.Dependent;

import java.util.concurrent.atomic.AtomicInteger;

/**
 * Dependent bean that counts how often it was destroyed.
 */
@Dependent
public class DependentHelper {
    static final AtomicInteger DESTROYED = new AtomicInteger();

    public String hello() {
        return "hello";
    }

    @PreDestroy
    void destroy() {
        DESTROYED.incrementAndGet();
    }
}
