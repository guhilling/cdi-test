package de.hilling.junit.cdi.microprofile.internal;

import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicReference;

import jakarta.enterprise.inject.Vetoed;

import org.eclipse.microprofile.config.spi.ConfigSource;

/**
 * The values of {@link de.hilling.junit.cdi.microprofile.ConfigPropertyValue} for the running test, as a source of
 * the application's own configuration.
 * <p>
 * MicroProfile Config finds this class through {@code META-INF/services}, so it is part of the {@code Config} that
 * {@code ConfigProvider.getConfig()}, {@code @Inject Config} and {@code @ConfigProperty} use. The service loader
 * creates the instance, not CDI. That is why the values are static: every instance shows the values of the running
 * test. cdi-test runs only one test at a time in a JVM.
 * </p>
 */
@Vetoed
public final class TestConfigSource implements ConfigSource {

    /**
     * Higher than system properties (400), environment variables (300) and
     * {@code microprofile-config.properties} (100).
     */
    static final int ORDINAL = 10000;

    static final String NAME = "cdi-test @ConfigPropertyValue";

    private static final AtomicReference<Map<String, String>> VALUES = new AtomicReference<>(Map.of());

    /**
     * Called by the service loader.
     */
    public TestConfigSource() {
        // no state of its own
    }

    static void setValues(Map<String, String> testValues) {
        VALUES.set(Map.copyOf(testValues));
    }

    static void clear() {
        VALUES.set(Map.of());
    }

    @Override
    public Map<String, String> getProperties() {
        return VALUES.get();
    }

    @Override
    public Set<String> getPropertyNames() {
        return VALUES.get().keySet();
    }

    @Override
    public String getValue(String propertyName) {
        return VALUES.get().get(propertyName);
    }

    @Override
    public String getName() {
        return NAME;
    }

    @Override
    public int getOrdinal() {
        return ORDINAL;
    }
}
