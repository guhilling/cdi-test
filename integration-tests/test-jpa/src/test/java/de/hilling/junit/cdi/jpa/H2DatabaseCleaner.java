package de.hilling.junit.cdi.jpa;

import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

import de.hilling.junit.cdi.jee.jpa.DatabaseCleaner;

/**
 * Deletes the rows of all tables before each test. Keeps the table {@code SEQUENCE}, in which EclipseLink keeps its
 * id sequences.
 */
public class H2DatabaseCleaner implements DatabaseCleaner {

    @Override
    public void run(Connection connection) throws SQLException {
        DatabaseMetaData metaData = connection.getMetaData();
        try (ResultSet tables = metaData.getTables(null, "PUBLIC", null, new String[]{"TABLE"});
             Statement statement = connection.createStatement()) {
            while (tables.next()) {
                String tableName = tables.getString("TABLE_NAME");
                if (!tableName.equals("SEQUENCE")) {
                    statement.execute("delete from " + tableName);
                }
            }
        }
        connection.commit();
    }
}
