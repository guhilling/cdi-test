package de.hilling.junit.cdi.jpa.internal;

import java.sql.Driver;
import java.sql.SQLException;
import java.time.Duration;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.arjuna.ats.arjuna.common.CoreEnvironmentBean;
import com.arjuna.ats.arjuna.common.arjPropertyManager;
import com.arjuna.ats.jta.TransactionManager;
import com.arjuna.ats.jta.common.jtaPropertyManager;

import de.hilling.junit.cdi.CdiTestException;
import io.agroal.api.AgroalDataSource;
import io.agroal.api.configuration.supplier.AgroalDataSourceConfigurationSupplier;
import io.agroal.api.security.NamePrincipal;
import io.agroal.api.security.SimplePassword;
import io.agroal.narayana.NarayanaTransactionIntegration;

/**
 * Data sources whose connections take part in the JTA transaction, for JTA units that name a JDBC URL.
 * <p>
 * A JTA unit that only names a JDBC URL gets its connections from the provider's own pool, and these connections
 * are not enlisted in the JTA transaction: a rollback keeps the rows that were flushed before. So cdi-test gives such
 * a unit a data source of its own, an Agroal pool connected to Narayana. The provider receives it as
 * {@code jakarta.persistence.jtaDataSource}.
 * </p>
 */
final class JtaDataSources {
    private static final Logger LOG = LoggerFactory.getLogger(JtaDataSources.class);

    static final String JTA_DATA_SOURCE = "jakarta.persistence.jtaDataSource";

    private static final int MAX_CONNECTIONS = 20;

    private static boolean lastResourcesConfigured;

    private JtaDataSources() {
    }

    /**
     * A data source for the unit, if it is a JTA unit that names a JDBC URL and no data source or connection provider
     * of its own.
     *
     * @param unit the unit as written in {@code persistence.xml}.
     * @return a new data source, or null if the unit does not need one.
     */
    static AgroalDataSource create(PersistenceXml.Unit unit) {
        String url = url(unit);
        if (url == null) {
            return null;
        }
        configureLastResources();
        LOG.debug("persistence unit {}: JTA data source for {}", unit.name(), url);
        String driver = unit.property("jakarta.persistence.jdbc.driver", "javax.persistence.jdbc.driver",
                                      "hibernate.connection.driver_class");
        String user = unit.property("jakarta.persistence.jdbc.user", "javax.persistence.jdbc.user",
                                    "hibernate.connection.username", "hibernate.connection.user");
        String password = unit.property("jakarta.persistence.jdbc.password", "javax.persistence.jdbc.password",
                                        "hibernate.connection.password");
        AgroalDataSourceConfigurationSupplier configuration = new AgroalDataSourceConfigurationSupplier();
        configuration.connectionPoolConfiguration(pool -> {
            pool.maxSize(MAX_CONNECTIONS)
                .acquisitionTimeout(Duration.ofSeconds(30))
                .transactionIntegration(new NarayanaTransactionIntegration(
                        TransactionManager.transactionManager(),
                        jtaPropertyManager.getJTAEnvironmentBean().getTransactionSynchronizationRegistry()));
            pool.connectionFactoryConfiguration(factory -> {
                factory.jdbcUrl(url);
                if (driver != null) {
                    factory.connectionProviderClass(driverClass(unit, driver));
                }
                if (user != null) {
                    factory.principal(new NamePrincipal(user));
                }
                if (password != null) {
                    factory.credential(new SimplePassword(password));
                }
                return factory;
            });
            return pool;
        });
        try {
            return AgroalDataSource.from(configuration);
        } catch (SQLException e) {
            throw new CdiTestException("creating the JTA data source of persistence unit " + unit.name()
                                       + " failed", e);
        }
    }

    /**
     * @return the JDBC URL of the unit if it gets a data source here: a JTA unit that names a URL and no data source
     *         or connection provider of its own. Otherwise null.
     */
    static String url(PersistenceXml.Unit unit) {
        if (!unit.jta() || hasOwnConnections(unit)) {
            return null;
        }
        return unit.property("jakarta.persistence.jdbc.url", "javax.persistence.jdbc.url", "hibernate.connection.url");
    }

    /**
     * The connections of these data sources take part in the transaction as "last resources" (one-phase commit).
     * Narayana allows only one of them per transaction, unless {@code allowMultipleLastResources} is set; and once it is
     * set, Narayana warns that this is unsafe (ARJUNA012142), whether a transaction uses several or not. So cdi-test
     * sets it only if {@code persistence.xml} has more than one unit that gets a data source here. It never clears a
     * value set in a {@code jbossts-properties.xml} of the tests.
     * <p>
     * Narayana reads the setting once, when the first last resource takes part in a transaction. That can only happen
     * after the first data source has been created, so it is set here, before that.
     * </p>
     */
    private static synchronized void configureLastResources() {
        if (lastResourcesConfigured) {
            return;
        }
        lastResourcesConfigured = true;
        List<String> units = PersistenceXml.all().stream()
                                           .filter(unit -> url(unit) != null)
                                           .map(PersistenceXml.Unit::name)
                                           .toList();
        if (units.size() > 1) {
            LOG.debug("JTA units with a data source of cdi-test: {}; several last resources allowed", units);
            CoreEnvironmentBean core = arjPropertyManager.getCoreEnvironmentBean();
            core.setAllowMultipleLastResources(true);
            // Narayana then warns only for the first transaction that uses several of them
            core.setDisableMultipleLastResourcesWarning(true);
        }
    }

    /**
     * A unit with a data source or a connection provider of its own keeps it. The user is then responsible for
     * connections that take part in the JTA transaction.
     */
    private static boolean hasOwnConnections(PersistenceXml.Unit unit) {
        return unit.jtaDataSource() != null
               || unit.property(JTA_DATA_SOURCE, "javax.persistence.jtaDataSource",
                                "hibernate.connection.datasource", "hibernate.connection.provider_class") != null;
    }

    private static Class<?> driverClass(PersistenceXml.Unit unit, String driver) {
        try {
            Class<?> driverClass = Class.forName(driver, true, classLoader());
            if (!Driver.class.isAssignableFrom(driverClass)) {
                throw new CdiTestException("JDBC driver " + driver + " of persistence unit " + unit.name()
                                           + " is no java.sql.Driver");
            }
            return driverClass;
        } catch (ClassNotFoundException e) {
            throw new CdiTestException("JDBC driver " + driver + " of persistence unit " + unit.name()
                                       + " not found", e);
        }
    }

    private static ClassLoader classLoader() {
        ClassLoader contextClassLoader = Thread.currentThread().getContextClassLoader();
        return contextClassLoader != null ? contextClassLoader : JtaDataSources.class.getClassLoader();
    }
}
