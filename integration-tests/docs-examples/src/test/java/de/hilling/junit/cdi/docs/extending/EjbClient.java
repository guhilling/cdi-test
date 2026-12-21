package de.hilling.junit.cdi.docs.extending;

import de.hilling.junit.cdi.docs.tutorial.Registration;
import jakarta.ejb.EJB;

/**
 * Has an {@code @EJB} field, which cdi-test-annotations.properties turns into {@code @Inject}.
 */
public class EjbClient {

    @EJB
    private Registration registration;

    public Registration getRegistration() {
        return registration;
    }
}
