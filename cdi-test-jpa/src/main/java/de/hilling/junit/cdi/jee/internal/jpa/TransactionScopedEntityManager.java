package de.hilling.junit.cdi.jee.internal.jpa;

import jakarta.persistence.EntityManager;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;

import de.hilling.junit.cdi.ContextControlWrapper;

/**
 * The {@link EntityManager} that is injected for {@code @PersistenceContext}.
 * <p>
 * It is a proxy and holds no state. Every call goes to the {@link EntityManager} that {@link TestEntityResources}
 * returns for the current thread: the one of the active JTA transaction for a JTA unit, otherwise the one of the
 * thread. This is how a container-managed, transaction-scoped entity manager behaves, so beans may keep the injected
 * object in a field and share it between threads.
 * </p>
 */
final class TransactionScopedEntityManager implements InvocationHandler {

    private final String unitName;
    private volatile TestEntityResources testEntityResources;

    private TransactionScopedEntityManager(String unitName) {
        this.unitName = unitName;
    }

    static EntityManager create(String unitName) {
        return (EntityManager) Proxy.newProxyInstance(TransactionScopedEntityManager.class.getClassLoader(),
                                                      new Class<?>[]{EntityManager.class},
                                                      new TransactionScopedEntityManager(unitName));
    }

    @Override
    public Object invoke(Object proxy, Method method, Object[] args) throws Throwable {
        switch (method.getName()) {
            case "equals":
                if (method.getParameterCount() == 1) {
                    return proxy == args[0];
                }
                break;
            case "hashCode":
                if (method.getParameterCount() == 0) {
                    return System.identityHashCode(proxy);
                }
                break;
            case "toString":
                if (method.getParameterCount() == 0) {
                    return "EntityManager of persistence unit " + unitName;
                }
                break;
            case "close":
                if (method.getParameterCount() == 0) {
                    throw new IllegalStateException(
                    "the EntityManager of unit " + unitName + " is managed by cdi-test and must not be closed");
                }
                break;
            default:
                break;
        }
        EntityManager target = testEntityResources().resolveEntityManager(unitName);
        try {
            return method.invoke(target, args);
        } catch (InvocationTargetException e) {
            throw e.getCause();
        }
    }

    private TestEntityResources testEntityResources() {
        TestEntityResources resources = testEntityResources;
        if (resources == null) {
            // a client proxy, so it can be kept for the whole run
            resources = ContextControlWrapper.getInstance().getContextualReference(TestEntityResources.class);
            testEntityResources = resources;
        }
        return resources;
    }
}
