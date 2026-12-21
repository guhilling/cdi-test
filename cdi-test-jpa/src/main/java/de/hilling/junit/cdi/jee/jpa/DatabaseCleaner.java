package de.hilling.junit.cdi.jee.jpa;

import java.sql.Connection;
import java.sql.SQLException;

/**
 * Hook for database cleanup.
 *
 * <p>
 *     If a bean for this interface is found it will be run when each test starts, before the transaction of the test
 *     begins. It runs once for every persistence unit that is used by a {@code @PersistenceContext} or
 *     {@code @PersistenceUnit} injection point, each time with a new, short-lived {@code EntityManager} and outside of
 *     any transaction. The cleaner commits its changes itself.
 * </p>
 */
public interface DatabaseCleaner {

    /**
     * Cleanup the database before test.
     *
     * @param connection SQL connection used for jpa.
     * @throws SQLException exception thrown during execution.
     */
    void run(Connection connection) throws SQLException;
}
