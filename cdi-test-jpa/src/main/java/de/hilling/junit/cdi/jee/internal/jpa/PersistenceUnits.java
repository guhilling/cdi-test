package de.hilling.junit.cdi.jee.internal.jpa;

import jakarta.enterprise.inject.spi.BeanManager;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.Persistence;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import de.hilling.junit.cdi.ContextControlWrapper;

/**
 * Owner of the {@link EntityManagerFactory} of every persistence unit.
 * <p>
 * A factory is created at its first use and then kept for the whole test run, like the container does it. All
 * factories are closed when the CDI container shuts down. There is only one CDI container per JVM, so this class has
 * one instance per JVM too.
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
            unitNames.add(unitName);
            BeanManager beanManager = ContextControlWrapper.getInstance().getContextualReference(BeanManager.class);
            Map<String, Object> props = new HashMap<>();
            props.put("jakarta.persistence.bean.manager", beanManager);
            props.put("javax.persistence.bean.manager", beanManager);
            factory = Persistence.createEntityManagerFactory(unitName, props);
            factories.put(unitName, factory);
        }
        return factory;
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
    }
}
