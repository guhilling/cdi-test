package de.hilling.junit.cdi.jee;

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

import de.hilling.junit.cdi.CdiTestJunitExtension;

/**
 * One test writes to two persistence units on two databases: the JTA unit {@code cdi-test} and the resource-local
 * unit {@code cdi-test-local}. The second one is injected with {@code @Inject} and a qualifier, through a producer
 * field.
 */
@ExtendWith(CdiTestJunitExtension.class)
@Transactional(Transactional.TxType.NEVER)
@DisplayName("Two persistence units in one test")
class TwoUnitsTest {
    private static final String COMPANY_URL = "jdbc:h2:mem:test-local";

    @PersistenceContext
    private EntityManager userEntityManager;

    @Inject
    @CompanyUnit
    private EntityManager companyEntityManager;

    @Inject
    private UserTransaction userTransaction;

    @Inject
    private UpdateCounter updateCounter;

    @Test
    @DisplayName("store into both databases, entity listeners run for both")
    void storeIntoTwoDatabases() throws Exception {
        UserEntity user = new UserEntity();
        userTransaction.begin();
        userEntityManager.persist(user);
        userTransaction.commit();

        companyEntityManager.getTransaction().begin();
        companyEntityManager.persist(new CompanyEntity());
        companyEntityManager.getTransaction().commit();

        assertTrue(UserTable.contains(user.getId()));
        assertEquals(1, UserTable.countRows());
        assertEquals(1, TableRows.count(COMPANY_URL, "CompanyEntity"));
        assertEquals(2, updateCounter.get());
    }
}
