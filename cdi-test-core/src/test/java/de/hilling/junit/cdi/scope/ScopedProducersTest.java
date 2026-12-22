package de.hilling.junit.cdi.scope;

import static org.junit.jupiter.api.Assertions.assertEquals;

import jakarta.enterprise.inject.Produces;
import jakarta.enterprise.inject.Vetoed;
import jakarta.inject.Inject;
import jakarta.inject.Qualifier;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import de.hilling.junit.cdi.CdiTestJunitExtension;

/**
 * Several producers in one class for {@link TestScoped} or {@link TestSuiteScoped} objects: each injection point gets
 * the object of its own producer.
 */
@ExtendWith(CdiTestJunitExtension.class)
class ScopedProducersTest {

    @Inject
    @First
    private Value first;
    @Inject
    @Second
    private Value second;
    @Inject
    private Apple apple;
    @Inject
    private Pear pear;
    @Inject
    @First
    private SuiteValue firstOfSuite;
    @Inject
    @Second
    private SuiteValue secondOfSuite;

    @Test
    void testScopedProducersOfOneTypeWithTwoQualifiers() {
        assertEquals("first", first.name(), "@First Value");
        assertEquals("second", second.name(), "@Second Value");
    }

    @Test
    void testScopedProducersOfTwoTypes() {
        assertEquals("apple", apple.name(), "Apple");
        assertEquals("pear", pear.name(), "Pear");
    }

    @Test
    void testSuiteScopedProducersOfOneTypeWithTwoQualifiers() {
        assertEquals("first", firstOfSuite.name(), "@First SuiteValue");
        assertEquals("second", secondOfSuite.name(), "@Second SuiteValue");
    }

    @Qualifier
    @Retention(RetentionPolicy.RUNTIME)
    @Target({ElementType.FIELD, ElementType.METHOD, ElementType.PARAMETER})
    @interface First {
    }

    @Qualifier
    @Retention(RetentionPolicy.RUNTIME)
    @Target({ElementType.FIELD, ElementType.METHOD, ElementType.PARAMETER})
    @interface Second {
    }

    @Vetoed
    public static class Value {
        private String name;

        protected Value() {
        }

        Value(String name) {
            this.name = name;
        }

        public String name() {
            return name;
        }
    }

    @Vetoed
    public static class SuiteValue {
        private String name;

        protected SuiteValue() {
        }

        SuiteValue(String name) {
            this.name = name;
        }

        public String name() {
            return name;
        }
    }

    @Vetoed
    public static class Apple {
        protected Apple() {
        }

        public String name() {
            return "apple";
        }
    }

    @Vetoed
    public static class Pear {
        protected Pear() {
        }

        public String name() {
            return "pear";
        }
    }

    public static class Producers {
        @Produces
        @TestScoped
        @First
        Value first() {
            return new Value("first");
        }

        @Produces
        @TestScoped
        @Second
        Value second() {
            return new Value("second");
        }

        @Produces
        @TestScoped
        Apple apple() {
            return new Apple();
        }

        @Produces
        @TestScoped
        Pear pear() {
            return new Pear();
        }

        @Produces
        @TestSuiteScoped
        @First
        SuiteValue firstOfSuite() {
            return new SuiteValue("first");
        }

        @Produces
        @TestSuiteScoped
        @Second
        SuiteValue secondOfSuite() {
            return new SuiteValue("second");
        }
    }
}
