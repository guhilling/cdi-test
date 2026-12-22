package de.hilling.junit.cdi.jpa;

import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.ResultSet;
import java.sql.SQLException;

import de.hilling.junit.cdi.jpa.DatabaseCleaner;

/**
 * Cleanup database.
 *
 * <p>
 * Brute force implementation.
 * </p>
 */
public class H2DatabaseCleaner implements DatabaseCleaner {

    public static final String USER_TABLE_IDENTIFIER = "TABLE";

    private static volatile SQLException failure;

    private static volatile String failBeforeCommitOn;

    /**
     * Let every following run fail with the given exception.
     *
     * @param exception exception to throw, {@code null} to clean again.
     */
    static void failWith(SQLException exception) {
        failure = exception;
    }

    /**
     * Let every following run on the database with the given JDBC URL delete the rows as usual, then fail before it
     * commits, so the deletes are left uncommitted on the connection.
     *
     * @param url JDBC URL of the database, {@code null} to clean again.
     */
    static void failBeforeCommitOn(String url) {
        failBeforeCommitOn = url;
    }

    public void run(Connection connection) throws SQLException {
        SQLException exception = failure;
        if (exception != null) {
            throw exception;
        }
        if (connection.getAutoCommit()) {
            throw new SQLException("the cleaner commits itself, so it must get a connection with auto-commit off");
        }
        DatabaseMetaData metaData = connection.getMetaData();
        ResultSet tables = metaData.getTables(null, "PUBLIC", null, new String[]{USER_TABLE_IDENTIFIER});
        while (tables.next()) {
            String tableName = tables.getString("TABLE_NAME");
            if(!tableName.equals("SEQUENCE")) {
                connection.prepareStatement("delete from " + tableName).execute();
            }
        }
        String failingUrl = failBeforeCommitOn;
        if (failingUrl != null && failingUrl.equals(connection.getMetaData().getURL())) {
            throw new SQLException("cleaner fails on purpose before it commits the deletes on " + failingUrl);
        }
        connection.commit();
    }

}
