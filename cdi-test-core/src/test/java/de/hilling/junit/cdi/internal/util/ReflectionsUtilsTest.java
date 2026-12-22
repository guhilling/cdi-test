package de.hilling.junit.cdi.internal.util;

import static org.junit.jupiter.api.Assertions.*;

import jakarta.enterprise.inject.Vetoed;
import jakarta.inject.Inject;

import org.junit.jupiter.api.Test;

import de.hilling.junit.cdi.ContextControlWrapper;
import de.hilling.junit.cdi.beans.StrangeName$Object;
import de.hilling.junit.cdi.service.SampleService;

class ReflectionsUtilsTest {

    @Test
    void dontProxySystemClasses() {
        assertFalse(ReflectionsUtils.shouldProxyCdiType(Integer.class));
        assertFalse(ReflectionsUtils.shouldProxyCdiType(ContextControlWrapper.class));
        assertFalse(ReflectionsUtils.shouldProxyCdiType(SampleEnum.class));
    }

    @Test
    void proxyPlainClasses() {
        assertTrue(ReflectionsUtils.shouldProxyCdiType(SampleService.class));
    }

    @Test
    void dontProxyPrivateConstructor() {
        assertFalse(ReflectionsUtils.shouldProxyCdiType(ReflectionsUtils.class));
    }

    @Test
    void proxyClassesWithANonPrivateConstructorTheContainerCanCall() {
        assertTrue(ReflectionsUtils.shouldProxyCdiType(ClassWithProtectedDefaultConstructor.class));
        assertTrue(ReflectionsUtils.shouldProxyCdiType(ClassWithPackagePrivateDefaultConstructor.class));
        assertTrue(ReflectionsUtils.shouldProxyCdiType(ClassWithInjectConstructor.class));
        assertTrue(ReflectionsUtils.shouldProxyCdiType(StrangeName$Object.class));
    }

    @Test
    void reasonForAClassThatIsNotProxied() {
        assertNull(ReflectionsUtils.whyNotReplaceable(SampleService.class));
        assertTrue(ReflectionsUtils.whyNotReplaceable(FinalClass.class).contains("final"));
        assertTrue(ReflectionsUtils.whyNotReplaceable(ClassWithPrivateDefaultConstructor.class).contains("constructor"));
        assertTrue(ReflectionsUtils.whyNotReplaceable(ClassWithPackagePrivateFinalMethod.class).contains("final method"));
        assertTrue(ReflectionsUtils.whyNotReplaceable(Integer.class).contains("java.lang"));
    }

    @Test
    void dontProxyPrimitives() {
        assertFalse(ReflectionsUtils.shouldProxyCdiType(Integer.TYPE));
    }

    @Test
    void dontProxyNonProxyableClasses() {
        assertFalse(ReflectionsUtils.shouldProxyCdiType(FinalClass.class));
        assertFalse(ReflectionsUtils.shouldProxyCdiType(ClassWithoutDefaultConstructor.class));
        assertFalse(ReflectionsUtils.shouldProxyCdiType(ClassWithPrivateDefaultConstructor.class));
        assertFalse(ReflectionsUtils.shouldProxyCdiType(SampleEnum.class));
        assertFalse(ReflectionsUtils.shouldProxyCdiType(ClassWithFinalMethod.class));
        assertFalse(ReflectionsUtils.shouldProxyCdiType(SubClassOfClassWithFinalMethod.class));
        assertFalse(ReflectionsUtils.shouldProxyCdiType(ClassWithPackagePrivateFinalMethod.class));
        assertFalse(ReflectionsUtils.shouldProxyCdiType(SubClassOfClassWithProtectedFinalMethod.class));
        assertFalse(ReflectionsUtils.shouldProxyCdiType(new Object() {
        }.getClass()));
    }

    public enum SampleEnum {
        ONE,
        TWO
    }

    public static final class FinalClass {
    }

    public static class ClassWithoutDefaultConstructor {
        public ClassWithoutDefaultConstructor(String name) {
        }
    }

    public static class SubClassOfClassWithFinalMethod extends ClassWithFinalMethod {
    }

    public static class ClassWithFinalMethod {
        public final void work() {
        }
    }

    public static class ClassWithProtectedDefaultConstructor {
        protected ClassWithProtectedDefaultConstructor() {
        }
    }

    public static class ClassWithPackagePrivateDefaultConstructor {
        ClassWithPackagePrivateDefaultConstructor() {
        }
    }

    /**
     * Vetoed, because there is no bean of type String to inject.
     */
    @Vetoed
    public static class ClassWithInjectConstructor {
        @Inject
        ClassWithInjectConstructor(String name) {
        }
    }

    public static class ClassWithPackagePrivateFinalMethod {
        final void work() {
        }
    }

    public static class ClassWithProtectedFinalMethod {
        protected final void work() {
        }
    }

    public static class SubClassOfClassWithProtectedFinalMethod extends ClassWithProtectedFinalMethod {
    }

    public static class ClassWithPrivateDefaultConstructor {
        private ClassWithPrivateDefaultConstructor() {
        }
    }
}
