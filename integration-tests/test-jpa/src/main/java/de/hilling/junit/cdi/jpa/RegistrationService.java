package de.hilling.junit.cdi.jpa;

import java.io.Serializable;

import jakarta.ejb.Stateless;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

/**
 * A stateless EJB that stores through a resource-local unit with EclipseLink as provider.
 */
@Stateless
public class RegistrationService implements Serializable {

    @PersistenceContext(unitName = "cdi-test-eclipselink")
    private EntityManager entityManager;

    /**
     * Store a registration with a greeting for the given name.
     *
     * @param name the name of the person to be greeted.
     * @return the greeting.
     */
    public String register(String name) {
        UserRegistrationEntity registration = new UserRegistrationEntity();
        String greeting = "Hello " + name;
        registration.setUserName(greeting);
        entityManager.persist(registration);
        return greeting;
    }
}
