package de.hilling.junit.cdi.jpa;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * Reads the user table with plain JDBC, so no {@link jakarta.persistence.EntityManager} (and no first-level cache)
 * is involved.
 */
final class UserTable {
    private static final String URL = "jdbc:h2:mem:test";

    private UserTable() {
    }

    static long countRows() throws SQLException {
        try (Connection connection = DriverManager.getConnection(URL);
             Statement statement = connection.createStatement();
             ResultSet resultSet = statement.executeQuery("select count(*) from UserEntity")) {
            resultSet.next();
            return resultSet.getLong(1);
        }
    }

    static String name(long id) throws SQLException {
        try (Connection connection = DriverManager.getConnection(URL);
             Statement statement = connection.createStatement();
             ResultSet resultSet = statement.executeQuery("select name from UserEntity where id = " + id)) {
            if (!resultSet.next()) {
                throw new IllegalStateException("no user with id " + id);
            }
            return resultSet.getString(1);
        }
    }

    static boolean contains(long id) throws SQLException {
        try (Connection connection = DriverManager.getConnection(URL);
             Statement statement = connection.createStatement();
             ResultSet resultSet = statement.executeQuery("select count(*) from UserEntity where id = " + id)) {
            resultSet.next();
            return resultSet.getLong(1) == 1;
        }
    }
}
