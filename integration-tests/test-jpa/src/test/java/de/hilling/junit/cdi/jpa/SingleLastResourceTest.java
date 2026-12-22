package de.hilling.junit.cdi.jpa;

import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

import static org.junit.jupiter.api.Assertions.assertFalse;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import com.arjuna.ats.arjuna.common.CoreEnvironmentBean;
import com.arjuna.ats.arjuna.common.arjPropertyManager;

import de.hilling.junit.cdi.CdiTestJunitExtension;

/**
 * This module has one JTA unit with a data source of cdi-test. Narayana then keeps its default of one last resource
 * per transaction, and does not warn that several are allowed (ARJUNA012142).
 */
@ExtendWith(CdiTestJunitExtension.class)
class SingleLastResourceTest {

    @PersistenceContext(unitName = "cdi-test-unit")
    private EntityManager entityManager;

    @Inject
    private EntitySupport entitySupport;

    @Test
    void severalLastResourcesStayDisallowed() {
        entityManager.persist(entitySupport.createGunnar());
        // the connection of the unit now takes part in the transaction of the test, as a last resource
        entityManager.flush();

        CoreEnvironmentBean core = arjPropertyManager.getCoreEnvironmentBean();
        assertFalse(core.isAllowMultipleLastResources());
        assertFalse(core.isDisableMultipleLastResourcesWarning());
    }
}
