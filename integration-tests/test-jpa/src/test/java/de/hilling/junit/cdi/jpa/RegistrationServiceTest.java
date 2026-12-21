package de.hilling.junit.cdi.jpa;

import java.util.List;

import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;

import org.eclipse.persistence.jpa.JpaEntityManager;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import de.hilling.junit.cdi.CdiTestJunitExtension;

/**
 * A {@code @Stateless} EJB with EclipseLink as provider. Both tests commit, so each one also shows that the database
 * was cleaned before it started.
 */
@ExtendWith(CdiTestJunitExtension.class)
class RegistrationServiceTest {

    private static final String NAME = "Gunnar";

    @Inject
    private RegistrationService registrationService;

    @PersistenceContext(unitName = "cdi-test-eclipselink")
    private EntityManager entityManager;

    @Test
    void register() {
        assertInstanceOf(JpaEntityManager.class, entityManager.getDelegate(), "provider must be EclipseLink");
        assertRegistrations(0);
        registerAndCommit();
        List<UserRegistrationEntity> registrations = assertRegistrations(1);
        assertEquals("Hello " + NAME, registrations.get(0).getUserName());
    }

    @Test
    void registerAgain() {
        assertRegistrations(0);
        registerAndCommit();
        assertRegistrations(1);
    }

    private void registerAndCommit() {
        entityManager.getTransaction().begin();
        registrationService.register(NAME);
        entityManager.getTransaction().commit();
    }

    private List<UserRegistrationEntity> assertRegistrations(int expected) {
        List<UserRegistrationEntity> registrations =
        entityManager.createQuery("select e from UserRegistrationEntity e", UserRegistrationEntity.class)
                     .getResultList();
        assertEquals(expected, registrations.size());
        return registrations;
    }
}
