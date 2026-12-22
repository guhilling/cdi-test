package de.hilling.junit.cdi.microprofile;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import java.util.Map;
import java.util.stream.StreamSupport;

import org.eclipse.microprofile.config.ConfigProvider;
import org.eclipse.microprofile.config.spi.ConfigSource;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import de.hilling.junit.cdi.CdiTestJunitExtension;
import de.hilling.junit.cdi.microprofile.internal.TestConfigSource;

/**
 * The values of {@link ConfigPropertyValue} are one source of the application's configuration.
 */
@ExtendWith(CdiTestJunitExtension.class)
@ConfigPropertyValue(name = "source.class", value = "class")
class TestConfigSourceTest {

    @Test
    @ConfigPropertyValue(name = "source.method", value = "method")
    void oneSourceWithTheValuesOfTheTest() {
        List<ConfigSource> sources = testSources();
        assertEquals(1, sources.size());
        ConfigSource source = sources.get(0);
        assertEquals(Map.of("source.class", "class", "source.method", "method"), source.getProperties());
        assertEquals(10000, source.getOrdinal());
    }

    @Test
    void sourceWithTheValuesOfTheClass() {
        assertEquals(Map.of("source.class", "class"), testSources().get(0).getProperties());
    }

    private static List<ConfigSource> testSources() {
        return StreamSupport.stream(ConfigProvider.getConfig().getConfigSources().spliterator(), false)
                            .filter(TestConfigSource.class::isInstance)
                            .toList();
    }
}
