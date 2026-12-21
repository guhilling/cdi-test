package de.hilling.junit.cdi.setup;

import static org.mockito.Mockito.mock;

import jakarta.enterprise.inject.Produces;

import de.hilling.junit.cdi.service.OverriddenService;

/**
 * Produces a mock as a bean. Such a mock is the bean itself, so it must not be reported.
 */
public class MockProducer {

    @Produces
    @ProducedMock
    public OverriddenService produce() {
        return mock(OverriddenService.class);
    }
}
