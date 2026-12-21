package de.hilling.junit.cdi.docs.tutorial;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;

import de.hilling.junit.cdi.jpa.DatabaseCleaner;

// tag::class[]
public class MemberTableCleaner implements DatabaseCleaner {

    @Override
    public void run(Connection connection) throws SQLException {
        try (Statement statement = connection.createStatement()) {
            statement.executeUpdate("delete from Member");
        }
        connection.commit();
    }
}
// end::class[]
