package de.hilling.junit.cdi.lifecycle;

import jakarta.enterprise.util.AnnotationLiteral;
import jakarta.inject.Qualifier;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

import de.hilling.junit.cdi.scope.TestState;

/**
 * Qualifier to mark test events defined in {@link TestState}
 */
@Qualifier
@Target({ElementType.METHOD, ElementType.FIELD, ElementType.PARAMETER, ElementType.TYPE})
@Retention(RetentionPolicy.RUNTIME)
public @interface TestEvent {
    /**
     * The current {@link TestState}.
     * @return current {@link TestState}
     */
    TestState value();

    /**
     * Supports inline instantiation of the {@link TestEvent} qualifier.
     */
    final class Literal extends AnnotationLiteral<TestEvent> implements TestEvent {
        private static final long serialVersionUID = 1L;

        /**
         * The {@link TestState} of the event.
         */
        private final TestState value;

        /**
         * Create a qualifier for the given {@link TestState}.
         * @param value the {@link TestState} of the event.
         * @return the qualifier.
         */
        public static Literal of(TestState value) {
            return new Literal(value);
        }

        private Literal(TestState value) {
            this.value = value;
        }

        @Override
        public TestState value() {
            return value;
        }
    }
}
