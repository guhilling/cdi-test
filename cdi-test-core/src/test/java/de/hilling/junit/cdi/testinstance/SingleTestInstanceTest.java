package de.hilling.junit.cdi.testinstance;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import jakarta.inject.Inject;

import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import de.hilling.junit.cdi.CdiTestJunitExtension;
import de.hilling.junit.cdi.TestEnvironment;
import de.hilling.junit.cdi.service.SampleService;

/**
 * The container injects into the instance JUnit created; there is no second instance of the test class (issue #341).
 */
@ExtendWith(CdiTestJunitExtension.class)
class SingleTestInstanceTest {

    private static final AtomicInteger CONSTRUCTED = new AtomicInteger();
    private static final int           TESTS       = 3;

    @Inject
    private DependentHelper dependentHelper;

    @Inject
    private TestEnvironment testEnvironment;

    private SampleService fromInitializer;

    SingleTestInstanceTest() {
        CONSTRUCTED.incrementAndGet();
    }

    @Inject
    void initialize(SampleService sampleService) {
        fromInitializer = sampleService;
    }

    @BeforeAll
    static void reset() {
        CONSTRUCTED.set(0);
        DependentHelper.DESTROYED.set(0);
    }

    @Test
    void fieldIsInjected() {
        assertEquals("hello", dependentHelper.hello());
    }

    @Test
    void initializerMethodIsCalledOnTheRunningInstance() {
        assertNotNull(fromInitializer);
    }

    @Test
    void runningInstanceIsTheOnlyInstance() {
        assertSame(this, testEnvironment.getTestInstance());
        assertSame(this, testEnvironment.getCdiInstance());
    }

    @AfterAll
    static void constructedOncePerTestAndDependentBeansDestroyed() {
        assertEquals(TESTS, CONSTRUCTED.get(), "constructor calls");
        assertEquals(TESTS, DependentHelper.DESTROYED.get(), "@PreDestroy calls of the dependent bean");
    }
}
