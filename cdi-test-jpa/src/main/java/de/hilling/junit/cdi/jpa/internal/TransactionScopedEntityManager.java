package de.hilling.junit.cdi.jpa.internal;

import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;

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
 * <p>
 * The operations that Jakarta Persistence allows on such an entity manager only in a transaction ({@code persist},
 * {@code merge}, {@code remove}, {@code refresh}, {@code flush}, {@code lock}, and {@code find} with a lock) throw a
 * {@link jakarta.persistence.TransactionRequiredException} for a JTA unit if the thread has no active JTA
 * transaction.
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
        EntityManager target = needsTransaction(method, args)
                               ? testEntityResources().resolveEntityManagerInTransaction(unitName, method.getName())
                               : testEntityResources().resolveEntityManager(unitName);
        try {
            return method.invoke(target, args);
        } catch (InvocationTargetException e) {
            throw e.getCause();
        }
    }

    private static boolean needsTransaction(Method method, Object[] args) {
        return switch (method.getName()) {
            case "persist", "merge", "remove", "refresh", "flush", "lock" -> true;
            case "find" -> locks(args);
            default -> false;
        };
    }

    /**
     * Whether the arguments of {@code find} ask for a lock: a {@link LockModeType} other than {@code NONE}, also among
     * the {@code FindOption}s.
     */
    private static boolean locks(Object[] args) {
        for (Object arg : args) {
            if (arg instanceof Object[] options) {
                if (locks(options)) {
                    return true;
                }
            } else if (arg instanceof LockModeType lockMode && lockMode != LockModeType.NONE) {
                return true;
            }
        }
        return false;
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
