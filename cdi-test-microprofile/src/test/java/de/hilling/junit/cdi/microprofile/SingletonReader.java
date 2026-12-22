package de.hilling.junit.cdi.microprofile;

import jakarta.inject.Inject;
import jakarta.inject.Singleton;

import org.eclipse.microprofile.config.Config;
import org.eclipse.microprofile.config.inject.ConfigProperty;

/**
 * Like {@link ApplicationScopedReader}, but lives for the whole test run. Only {@link ValuesPerTestTest} uses it.
 */
@Singleton
public class SingletonReader {

    @Inject
    @ConfigProperty(name = "reset.value")
    String atInjection;

    @Inject
    Config config;

    public String atInjection() {
        return atInjection;
    }

    public String atCall() {
        return config.getValue("reset.value", String.class);
    }
}
