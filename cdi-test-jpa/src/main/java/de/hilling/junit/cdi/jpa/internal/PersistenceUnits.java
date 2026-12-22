package de.hilling.junit.cdi.jpa.internal;

import jakarta.enterprise.inject.spi.BeanManager;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.Persistence;
import jakarta.persistence.PersistenceUnitTransactionType;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import de.hilling.junit.cdi.CdiTestException;
import de.hilling.junit.cdi.ContextControlWrapper;
import io.agroal.api.AgroalDataSource;

/**
 * Owner of the {@link EntityManagerFactory} of every persistence unit.
 * <p>
 * A factory is created at its first use and then kept for the whole test run, like the container does it. All
 * factories are closed when the CDI container shuts down. There is only one CDI container per JVM, so this class has
 * one instance per JVM too.
 * </p>
 * <p>
 * A JTA unit that names only a JDBC URL gets a data source from {@link JtaDataSources}, so its connections take part
 * in the JTA transaction. It is closed after the factory.
 * </p>
 * <p>
 * The class also knows the names of all units used by {@code @PersistenceContext} or {@code @PersistenceUnit}
 * injection points. Weld registers them while it boots, so they are known before the first test starts.
 * </p>
 */
final class PersistenceUnits {
    private static final Logger LOG = LoggerFactory.getLogger(PersistenceUnits.class);

    private static final PersistenceUnits INSTANCE = new PersistenceUnits();

    private final Set<String>                       unitNames = new LinkedHashSet<>();
    private final Map<String, EntityManagerFactory> factories = new ConcurrentHashMap<>();
    private final Map<String, AgroalDataSource>     dataSources = new ConcurrentHashMap<>();

    private PersistenceUnits() {
    }

    static PersistenceUnits getInstance() {
        return INSTANCE;
    }

    /**
     * Remember a unit that is used by an injection point.
     *
     * @param unitName name of the persistence unit.
     */
    synchronized void register(String unitName) {
        unitNames.add(unitName);
    }

    /**
     * @return names of all units known so far, in the order they were registered.
     */
    synchronized List<String> unitNames() {
        return new ArrayList<>(unitNames);
    }

    /**
     * The factory of the given unit, created at the first call.
     *
     * @param unitName name of the persistence unit.
     * @return the factory, open.
     */
    EntityManagerFactory factory(String unitName) {
        EntityManagerFactory factory = factories.get(unitName);
        if (factory != null && factory.isOpen()) {
            return factory;
        }
        return createFactory(unitName);
    }

    private synchronized EntityManagerFactory createFactory(String unitName) {
        EntityManagerFactory factory = factories.get(unitName);
        if (factory == null || !factory.isOpen()) {
            BeanManager beanManager = ContextControlWrapper.getInstance().getContextualReference(BeanManager.class);
            Map<String, Object> props = new HashMap<>();
            props.put("jakarta.persistence.bean.manager", beanManager);
            props.put("javax.persistence.bean.manager", beanManager);
            AgroalDataSource dataSource = PersistenceXml.find(unitName).map(JtaDataSources::create).orElse(null);
            if (dataSource != null) {
                props.put(JtaDataSources.JTA_DATA_SOURCE, dataSource);
            }
            try {
                factory = Persistence.createEntityManagerFactory(unitName, props);
                verifySupported(unitName, factory);
            } catch (RuntimeException e) {
                if (dataSource != null) {
                    dataSource.close();
                }
                throw e;
            }
            unitNames.add(unitName);
            factories.put(unitName, factory);
            if (dataSource != null) {
                dataSources.put(unitName, dataSource);
            }
        }
        return factory;
    }

    /**
     * cdi-test cannot connect EclipseLink to the JTA transaction: EclipseLink finds the transaction manager only through
     * JNDI or a server platform of its own.
     */
    private static void verifySupported(String unitName, EntityManagerFactory factory) {
        if (factory.getTransactionType() == PersistenceUnitTransactionType.JTA
            && factory.getClass().getName().startsWith("org.eclipse.persistence.")) {
            factory.close();
            throw new CdiTestException("Persistence unit " + unitName + " is a JTA unit with EclipseLink. cdi-test"
                                       + " supports JTA units only with Hibernate. Use Hibernate for this unit, or"
                                       + " make it a resource-local unit (transaction-type=\"RESOURCE_LOCAL\") and"
                                       + " use entityManager.getTransaction().");
        }
    }

    /**
     * Close all factories. Called when the CDI container shuts down.
     */
    synchronized void closeAll() {
        factories.forEach((unitName, factory) -> {
            try {
                if (factory.isOpen()) {
                    LOG.debug("closing EntityManagerFactory of unit {}", unitName);
                    factory.close();
                }
            } catch (RuntimeException e) {
                LOG.warn("closing EntityManagerFactory of unit {} failed", unitName, e);
            }
        });
        factories.clear();
        dataSources.forEach((unitName, dataSource) -> {
            try {
                dataSource.close();
            } catch (RuntimeException e) {
                LOG.warn("closing the JTA data source of unit {} failed", unitName, e);
            }
        });
        dataSources.clear();
    }
}
