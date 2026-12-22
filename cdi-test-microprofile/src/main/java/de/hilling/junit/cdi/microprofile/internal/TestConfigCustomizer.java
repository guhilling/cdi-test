package de.hilling.junit.cdi.microprofile.internal;

import jakarta.enterprise.inject.Vetoed;

import io.smallrye.config.SmallRyeConfigBuilder;
import io.smallrye.config.SmallRyeConfigBuilderCustomizer;

/**
 * Turns off SmallRye's cache of property names. The names of {@link TestConfigSource} change with every test, and a
 * cached name list would hide new names from {@code Map} and indexed properties, and keep names of an earlier test.
 * <p>
 * SmallRye finds this class through {@code META-INF/services}. Values are never cached, so they need nothing like it.
 * </p>
 */
@Vetoed
public final class TestConfigCustomizer implements SmallRyeConfigBuilderCustomizer {

    /**
     * Called by the service loader.
     */
    public TestConfigCustomizer() {
        // no state
    }

    @Override
    public void configBuilder(SmallRyeConfigBuilder builder) {
        builder.setCachePropertyNames(false);
    }
}
