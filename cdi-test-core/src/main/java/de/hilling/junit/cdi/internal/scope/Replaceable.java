package de.hilling.junit.cdi.internal.scope;

import jakarta.enterprise.util.AnnotationLiteral;
import jakarta.interceptor.InterceptorBinding;

import java.lang.annotation.*;

/**
 * Marker interface used internally by the {@link de.hilling.junit.cdi.internal.scope.TestScopeExtension} to
 * mark classes that can be mocked or replaced by other test beans.
 */
@Inherited
@InterceptorBinding
@Target({ElementType.METHOD, ElementType.TYPE})
@Retention(RetentionPolicy.RUNTIME)
public @interface Replaceable {

    /**
     * Supports inline instantiation of the {@link Replaceable} interceptor binding.
     */
    final class Literal extends AnnotationLiteral<Replaceable> implements Replaceable {
        private static final long serialVersionUID = 1L;

        /**
         * Default instance of the {@link Replaceable} interceptor binding.
         */
        public static final Literal INSTANCE = new Literal();

        private Literal() {
        }
    }
}
