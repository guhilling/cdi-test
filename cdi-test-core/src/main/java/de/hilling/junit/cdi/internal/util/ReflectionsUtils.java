package de.hilling.junit.cdi.internal.util;

import jakarta.inject.Inject;

import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;

import de.hilling.junit.cdi.annotations.BypassTestInterceptor;

/**
 * Utilities for reflection access.
 */
public final class ReflectionsUtils {

    private static final String[] SYSTEM_PACKAGES = {"java", "javax", "com.sun", "org.apache.deltaspike", "org.jboss", "org.wildfly", "jakarta"};

    private ReflectionsUtils() {
    }

    /**
     * Determine if a proxy should be created for the given class.
     * <p>The following classes will be excluded:</p>
     * <ul>
     * <li>System classes, including those from weld.</li>
     * <li>Classes that are not proxyable.</li>
     * </ul>
     *
     * @param javaClass class to verify
     * @param <X>       type of class
     *
     * @return true if a cdi proxy should be created.
     */
    public static <X> boolean shouldProxyCdiType(Class<X> javaClass) {
        return whyNotReplaceable(javaClass) == null;
    }

    /**
     * The one rule for which classes cdi-test marks as {@code @Replaceable}, so calls to their beans can be redirected
     * to a mock or a test implementation. The container must be able to create a subclass of such a class for the
     * interceptor.
     *
     * @param javaClass a class.
     * @return null if calls to beans of the class can be redirected, else why not, written to follow "because".
     */
    public static String whyNotReplaceable(Class<?> javaClass) {
        if (javaClass.isAnnotationPresent(BypassTestInterceptor.class)) {
            return "it is annotated with @BypassTestInterceptor";
        }
        if (isSystemClass(javaClass)) {
            return "cdi-test never redirects calls to classes in package " + javaClass.getPackageName();
        }
        if (javaClass.isAnonymousClass() || javaClass.isLocalClass()) {
            return "it is an anonymous or local class";
        }
        if (javaClass.isEnum()) {
            return "it is an enum";
        }
        if (Modifier.isFinal(javaClass.getModifiers())) {
            return "the class is final";
        }
        if (!hasConstructorForTheContainer(javaClass)) {
            return "it has no constructor that the container can call: one without parameters or one annotated with"
                   + " @Inject, and not private";
        }
        Method finalMethod = finalMethod(javaClass);
        if (finalMethod != null) {
            return "it has the final method " + finalMethod.getName() + "; only private and static methods may be final";
        }
        return null;
    }

    private static boolean hasConstructorForTheContainer(Class<?> javaClass) {
        for (Constructor<?> constructor : javaClass.getDeclaredConstructors()) {
            if (!Modifier.isPrivate(constructor.getModifiers())
                && (constructor.getParameterCount() == 0 || constructor.isAnnotationPresent(Inject.class))) {
                return true;
            }
        }
        return false;
    }

    /**
     * A final method that keeps the container from creating a subclass: not private and not static, declared in the
     * class or a superclass outside of {@code java.lang}.
     */
    private static Method finalMethod(Class<?> javaClass) {
        for (Class<?> clazz = javaClass; clazz != null; clazz = clazz.getSuperclass()) {
            if (clazz.getPackage() != null && clazz.getPackage().getName().startsWith("java.lang")) {
                continue;
            }
            for (Method method : clazz.getDeclaredMethods()) {
                int modifiers = method.getModifiers();
                if (Modifier.isFinal(modifiers) && !Modifier.isPrivate(modifiers) && !Modifier.isStatic(modifiers)) {
                    return method;
                }
            }
        }
        return null;
    }

    public static <X> boolean isSystemClass(Class<X> javaClass) {
        if (javaClass.isAnnotationPresent(BypassTestInterceptor.class)) {
            return true;
        }
        if (javaClass.getPackage() == null) {
            return false;
        }

        String packageName = javaClass.getPackage().getName();
        for (String packagePrefix : SYSTEM_PACKAGES) {
            if (packageName.startsWith(packagePrefix)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Whether cdi-test changes the annotations of the class (see {@code AnnotationReplacementBuilder}). This rule is
     * stricter than {@link #whyNotReplaceable(Class)}: it needs a public constructor without parameters.
     *
     * @param javaClass a class.
     * @param <X>       type of the class.
     * @return true if the annotations of the class may be changed.
     */
    public static <X> boolean isPossibleCdiBean(Class<X> javaClass) {
        if (javaClass.isAnonymousClass()) {
            return false;
        }
        if (javaClass.isEnum()) {
            return false;
        }
        if (Modifier.isFinal(javaClass.getModifiers())) {
            return false;
        }
        if (!hasPublicConstructor(javaClass)) {
            return false;
        }
        return !hasFinalMethods(javaClass);
    }

    private static <X> boolean hasFinalMethods(Class<X> javaClass) {
        Method[] methods = javaClass.getMethods();
        for (Method method : methods) {
            if (method.getDeclaringClass().getPackage() != null && method.getDeclaringClass().getPackage().getName()
                                                                         .startsWith("java.lang")) {
                continue;
            }
            if (Modifier.isFinal(method.getModifiers())) {
                return true;
            }
        }
        return false;
    }

    private static <X> boolean hasPublicConstructor(Class<X> javaClass) {
        try {
            javaClass.getConstructor();
            return true;
        } catch (NoSuchMethodException e) {
            return false;
        }
    }

}
