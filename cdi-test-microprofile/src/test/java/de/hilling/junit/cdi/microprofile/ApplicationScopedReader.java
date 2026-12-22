package de.hilling.junit.cdi.microprofile;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

import org.eclipse.microprofile.config.Config;
import org.eclipse.microprofile.config.inject.ConfigProperty;

/**
 * Reads {@code reset.value} once at injection and again at every call.
 */
@ApplicationScoped
public class ApplicationScopedReader {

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
