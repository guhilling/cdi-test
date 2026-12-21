package de.hilling.junit.cdi;

import static org.junit.jupiter.api.Assertions.assertEquals;

import jakarta.inject.Inject;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import de.hilling.junit.cdi.beans.Person;
import de.hilling.junit.cdi.service.SampleService;

/**
 * Test implementations are activated also for fields declared in a superclass of the test class.
 */
@ExtendWith(CdiTestJunitExtension.class)
class ActivateAlternativeFromSuperclassTest extends ActivateAlternativeFromSuperclassTestBase {
    @Inject
    private SampleService sampleService;

    @Test
    void callTestActivatedServiceFromSuperclassField() {
        sampleService.storePerson(new Person());
        assertEquals(1, testBackendService.getInvocations());
    }
}
