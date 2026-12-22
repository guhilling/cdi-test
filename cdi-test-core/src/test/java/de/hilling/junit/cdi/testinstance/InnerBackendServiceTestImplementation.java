package de.hilling.junit.cdi.testinstance;

import de.hilling.junit.cdi.annotations.ActivatableTestImplementation;
import de.hilling.junit.cdi.beans.Person;
import de.hilling.junit.cdi.service.BackendService;

/**
 * A second test implementation of {@link BackendService}, used by a {@code @Nested} class of
 * {@link NestedTestImplementationTest}.
 */
@ActivatableTestImplementation
public class InnerBackendServiceTestImplementation extends BackendService {

    private int invocations;

    @Override
    public String storePerson(Person person) {
        invocations++;
        return null;
    }

    public int getInvocations() {
        return invocations;
    }
}
