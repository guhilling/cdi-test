package de.hilling.junit.cdi.setup;

/**
 * Holds a nested bean, which cannot be replaced by a mock.
 */
public class BeanHolder {

    public static class NestedBean {

        public String name() {
            return "real";
        }
    }
}
