package de.hilling.junit.cdi.jpa;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * Counts the rows of a table with plain JDBC, so no {@link jakarta.persistence.EntityManager} (and no first-level
 * cache) is involved.
 */
final class TableRows {

    private TableRows() {
    }

    static long count(String url, String table) throws SQLException {
        try (Connection connection = DriverManager.getConnection(url);
             Statement statement = connection.createStatement();
             ResultSet resultSet = statement.executeQuery("select count(*) from " + table)) {
            resultSet.next();
            return resultSet.getLong(1);
        }
    }
}
