package de.hilling.junit.cdi.microprofile;

import static org.junit.jupiter.api.Assertions.assertEquals;

import jakarta.inject.Inject;

import org.eclipse.microprofile.config.Config;
import org.eclipse.microprofile.config.ConfigProvider;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import de.hilling.junit.cdi.CdiTestJunitExtension;
import io.smallrye.config.SmallRyeConfig;

/**
 * Every way to read the configuration sees the values of {@link ConfigPropertyValue}: there is only one
 * {@link Config}.
 */
@ExtendWith(CdiTestJunitExtension.class)
@ConfigPropertyValue(name = "file.value", value = "from test")
class ConfigAccessTest {

    @Inject
    private Config config;

    @Inject
    private SmallRyeConfig smallRyeConfig;

    @Test
    void configProviderInTheTestThread() {
        assertEquals("from test", ConfigProvider.getConfig().getValue("file.value", String.class));
    }

    @Test
    void injectedConfig() {
        assertEquals("from test", config.getValue("file.value", String.class));
    }

    @Test
    void injectedSmallRyeConfig() {
        assertEquals("from test", smallRyeConfig.getValue("file.value", String.class));
    }

    @Test
    void oneConfigOnly() {
        assertEquals(ConfigProvider.getConfig(), smallRyeConfig);
        assertEquals(ConfigProvider.getConfig().getConfigSources(), config.getConfigSources());
    }

    @Test
    @ConfigPropertyValue(name = "greeting.name", value = "Test")
    void expressionsUseTheValuesOfTheTest() {
        assertEquals("Hello Test", config.getValue("greeting.text", String.class));
    }

    @Test
    void expressionsUseTheValuesOfTheFile() {
        assertEquals("Hello World", config.getValue("greeting.text", String.class));
    }
}
