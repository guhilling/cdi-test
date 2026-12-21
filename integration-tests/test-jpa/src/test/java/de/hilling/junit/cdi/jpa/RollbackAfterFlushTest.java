package de.hilling.junit.cdi.jpa;

import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.transaction.Transactional;
import jakarta.transaction.UserTransaction;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import de.hilling.junit.cdi.CdiTestJunitExtension;

/**
 * A JTA unit configured with {@code hibernate.connection.url}: rows flushed before a rollback are gone.
 */
@ExtendWith(CdiTestJunitExtension.class)
@Transactional(Transactional.TxType.NEVER)
class RollbackAfterFlushTest {

    @PersistenceContext(unitName = "cdi-test-unit")
    private EntityManager entityManager;

    @Inject
    private UserTransaction userTransaction;

    @Inject
    private EntitySupport entitySupport;

    @Test
    void flushedRowIsGoneAfterRollback() throws Exception {
        userTransaction.begin();
        entityManager.persist(entitySupport.createGunnar());
        entityManager.flush();
        userTransaction.rollback();

        assertEquals(0, countUsers());
    }

    @Test
    void flushedRowIsStoredAfterCommit() throws Exception {
        userTransaction.begin();
        entityManager.persist(entitySupport.createGunnar());
        entityManager.flush();
        userTransaction.commit();

        assertEquals(1, countUsers());
    }

    private static long countUsers() throws SQLException {
        try (Connection connection = DriverManager.getConnection("jdbc:h2:mem:test");
             Statement statement = connection.createStatement();
             ResultSet resultSet = statement.executeQuery("select count(*) from UserEntity")) {
            resultSet.next();
            return resultSet.getLong(1);
        }
    }
}
