package de.hilling.junit.cdi.jpa;

import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.transaction.Transactional;
import jakarta.transaction.UserTransaction;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import com.arjuna.ats.arjuna.common.arjPropertyManager;

import de.hilling.junit.cdi.CdiTestJunitExtension;

/**
 * Two JTA units on two databases in one JTA transaction: both take part in it.
 */
@ExtendWith(CdiTestJunitExtension.class)
@Transactional(Transactional.TxType.NEVER)
@DisplayName("Two JTA units in one transaction")
class TwoJtaUnitsTest {
    private static final String SECOND_URL = "jdbc:h2:mem:test-second-jta";

    @PersistenceContext
    private EntityManager userEntityManager;

    @PersistenceContext(unitName = "cdi-test-second-jta")
    private EntityManager companyEntityManager;

    @Inject
    private UserTransaction userTransaction;

    @Test
    @DisplayName("commit stores into both databases")
    void commit() throws Exception {
        userTransaction.begin();
        storeIntoBoth();
        userTransaction.commit();

        assertEquals(1, UserTable.countRows());
        assertEquals(1, TableRows.count(SECOND_URL, "CompanyEntity"));
        assertTrue(arjPropertyManager.getCoreEnvironmentBean().isAllowMultipleLastResources(),
                   "persistence.xml has several JTA units with a data source of cdi-test");
    }

    @Test
    @DisplayName("rollback removes the flushed rows from both databases")
    void rollback() throws Exception {
        userTransaction.begin();
        storeIntoBoth();
        userTransaction.rollback();

        assertEquals(0, UserTable.countRows());
        assertEquals(0, TableRows.count(SECOND_URL, "CompanyEntity"));
    }

    private void storeIntoBoth() {
        userEntityManager.persist(new UserEntity());
        userEntityManager.flush();
        companyEntityManager.persist(new CompanyEntity());
        companyEntityManager.flush();
    }
}
