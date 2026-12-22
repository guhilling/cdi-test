package de.hilling.junit.cdi.jpa;

import java.sql.Connection;
import java.sql.SQLException;

/**
 * Hook for database cleanup.
 *
 * <p>
 *     If a bean for this interface is found it will be run when each test starts, before the transaction of the test
 *     begins. It runs once for every persistence unit that is used by a {@code @PersistenceContext} or
 *     {@code @PersistenceUnit} injection point, each time with a new, short-lived {@code EntityManager}. It gets the
 *     JDBC connection of that {@code EntityManager} through {@code EntityManager.runWithConnection} (Jakarta
 *     Persistence 3.2), so it works with every provider that implements that method, for example Hibernate 7 and
 *     EclipseLink 5 (EclipseLink for resource-local units only; cdi-test supports JTA units only with Hibernate).
 * </p>
 * <p>
 *     For a resource-local unit the cleaner runs inside a resource-local transaction, because some providers hand out
 *     the connection only inside a transaction. For a JTA unit it runs outside of any transaction. In both cases the
 *     connection has auto-commit off, and the cleaner commits its changes itself.
 * </p>
 * <p>
 *     If the cleaner throws an exception, the test fails.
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
