package de.hilling.junit.cdi.microprofile;

import java.lang.annotation.Retention;
import java.lang.annotation.Target;

import static java.lang.annotation.ElementType.METHOD;
import static java.lang.annotation.ElementType.TYPE;
import static java.lang.annotation.RetentionPolicy.RUNTIME;

/**
 * Holds several {@link ConfigPropertyValue} annotations on one element. Java adds it for you when you repeat
 * {@link ConfigPropertyValue}.
 */
@Retention(RUNTIME)
@Target({METHOD, TYPE})
public @interface ConfigPropertyValues {
    /**
     * @return the values.
     */
    ConfigPropertyValue[] value();
}
