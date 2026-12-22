package de.hilling.junit.cdi.microprofile;


import java.lang.annotation.Repeatable;
import java.lang.annotation.Retention;
import java.lang.annotation.Target;

import static java.lang.annotation.ElementType.*;
import static java.lang.annotation.RetentionPolicy.RUNTIME;

/**
 * Sets a MicroProfile Config value for tests: on a test method for that test, on a test class for all its tests.
 * <p>
 * The values are a source of the application's own configuration with ordinal 10000. So they win over
 * {@code microprofile-config.properties}, system properties and environment variables, and everything sees them:
 * {@code @ConfigProperty} of any type, {@code @Inject Config}, {@code ConfigProvider.getConfig()} and expressions
 * like {@code ${name}} in other values.
 * </p>
 * <p>
 * Values come from the superclasses of the test class first, then from the test class. For a {@code @Nested} test
 * they come from the enclosing classes first, outermost first. The values of the test method come last. A later value
 * for the same name wins. Annotations on interfaces do not count.
 * </p>
 * <p>
 * The values are set before the test instances are injected and removed when the test has finished, after the beans
 * of the test are destroyed.
 * </p>
 * <p>
 * Limits:
 * </p>
 * <ul>
 *     <li>A required property (no {@code defaultValue}, not {@code Optional}) needs a value when the container
 *     starts, because SmallRye checks every injection point then, before any test runs. Put a value into
 *     {@code src/test/resources/META-INF/microprofile-config.properties}.</li>
 *     <li>A value read once stays as long as the object that read it. cdi-test destroys application scoped beans
 *     after every test, so they see the values of the current test, also in fields injected with
 *     {@code @ConfigProperty}. Objects that live longer than one test, for example {@code @Singleton} or
 *     {@code @TestSuiteScoped} beans, keep what they read when they were created. Let them read the value when they
 *     need it, for example through {@code Config}.</li>
 *     <li>{@code @ConfigMapping} and {@code @ConfigProperties} objects are created when the container starts and keep
 *     the values of that moment.</li>
 * </ul>
 */
@Retention(RUNTIME)
@Target({METHOD, TYPE})
@Repeatable(ConfigPropertyValues.class)
public @interface ConfigPropertyValue {

    /**
     * @return the name of the property.
     */
    String name();

    /**
     * @return the value of the property for the test.
     */
    String value();
}
