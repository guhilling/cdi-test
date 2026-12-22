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
     * The bean classes that the test implementation replaces. Without a value, it replaces its superclass. Calls are
     * redirected by the class of the bean, so an interface has no effect, and a test that activates such a test
     * implementation fails.
     * @return the replaced bean classes.
     */
    Class<?>[] value() default {};

    /**
     * Supports inline instantiation of the {@link ActivatableTestImplementation} annotation.
     */
    final class Literal extends AnnotationLiteral<ActivatableTestImplementation> implements ActivatableTestImplementation {
        private static final long serialVersionUID = 1L;

        /**
         * The bean classes to be replaced.
         */
        private final Class<?>[] value;

        /**
         * Create an annotation that replaces the given bean classes.
         * @param value the bean classes to be replaced.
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
