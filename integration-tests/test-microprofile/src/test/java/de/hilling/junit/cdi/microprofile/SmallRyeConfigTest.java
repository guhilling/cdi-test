package de.hilling.junit.cdi.microprofile;

import static org.junit.jupiter.api.Assertions.assertEquals;

import jakarta.inject.Inject;

import org.eclipse.microprofile.config.ConfigProvider;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import de.hilling.junit.cdi.CdiTestJunitExtension;
import io.smallrye.config.SmallRyeConfig;

/**
 * The values of {@link ConfigPropertyValue} reach SmallRye's own configuration: {@code ConfigProvider.getConfig()},
 * an injected {@link SmallRyeConfig} and a {@code @ConfigProperty} of a type with its own converter ({@link Horse}).
 */
@ExtendWith(CdiTestJunitExtension.class)
class SmallRyeConfigTest {

    @Inject
    private ControllerService controllerService;

    @Inject
    private SmallRyeConfig smallRyeConfig;

    @Test
    @ConfigPropertyValue(name = "some.string.property", value = "Hello Test")
    void configProviderSeesTheTestValue() {
        assertEquals("Hello Test", controllerService.getStringProperty());
        assertEquals("Hello Test", ConfigProvider.getConfig().getValue("some.string.property", String.class));
    }

    @Test
    @ConfigPropertyValue(name = "some.string.property", value = "Hello Test")
    void injectedSmallRyeConfigSeesTheTestValue() {
        assertEquals("Hello Test", controllerService.getStringProperty());
        assertEquals("Hello Test", smallRyeConfig.getValue("some.string.property", String.class));
    }

    @Test
    @ConfigPropertyValue(name = "some.horse.property", value = "Rih")
    void propertyWithACustomConverterSeesTheTestValue() {
        assertEquals("Rih", controllerService.getHorseProperty());
    }
}
