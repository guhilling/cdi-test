package de.hilling.junit.cdi.annotations;

import jakarta.enterprise.inject.Stereotype;
import jakarta.enterprise.util.AnnotationLiteral;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

import de.hilling.junit.cdi.scope.TestScoped;

/**
 * Use this annotation to mark Alternatives that can be enabled per test class.
 * <p>
 * A test implementation is active in a test if the test class injects it. In a {@code @Nested} test class, the test
 * implementations injected into the enclosing classes are active too. If an enclosing class and an inner class inject
 * different test implementations of the same class, the one of the inner class is used.
 * </p>
 */
@TestScoped
@Stereotype
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
public @interface ActivatableTestImplementation {
    /**
     * Enumerates the classes and/or interfaces that should be replaced by the injected bean.
     * @return activatable beans.
     */
    Class<?>[] value() default {};

    /**
     * Supports inline instantiation of the {@link ActivatableTestImplementation} annotation.
     */
    final class Literal extends AnnotationLiteral<ActivatableTestImplementation> implements ActivatableTestImplementation {
        private static final long serialVersionUID = 1L;

        /**
         * The classes and/or interfaces to be replaced.
         */
        private final Class<?>[] value;

        /**
         * Create an annotation that replaces the given classes and/or interfaces.
         * @param value the classes and/or interfaces to be replaced.
         * @return the annotation.
         */
        public static Literal of(Class<?>... value) {
            return new Literal(value);
        }

        private Literal(Class<?>[] value) {
            this.value = value.clone();
        }

        @Override
        public Class<?>[] value() {
            return value.clone();
        }
    }
}
