package de.hilling.junit.cdi.microprofile.internal;

import de.hilling.junit.cdi.annotations.GlobalTestImplementation;
import de.hilling.junit.cdi.scope.TestScoped;

import io.smallrye.config.PropertiesConfigSourceLoader;
import io.smallrye.config.SmallRyeConfigBuilder;

import org.eclipse.microprofile.config.Config;
import org.eclipse.microprofile.config.spi.ConfigSource;

import jakarta.annotation.PostConstruct;
import jakarta.annotation.Priority;
import jakarta.enterprise.context.Dependent;
import jakarta.enterprise.inject.Produces;
import jakarta.inject.Inject;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Priority(10000)
@TestScoped
public class TestScopedConfiguration implements ConfigSource {
    public static final String TEST_CONFIGURATION_NAME = "TEST_CASE_MICROPROFILE_CONFIGURATION";

    private static final String META_INF_MICROPROFILE_CONFIG_PROPERTIES = "META-INF/microprofile-config.properties";
    private static final String WEB_INF_MICROPROFILE_CONFIG_PROPERTIES  = "WEB-INF/classes/META-INF/microprofile-config.properties";

    @GlobalTestImplementation
    @Dependent
    @Produces
    private Config testConfig;

    @Inject
    private TestPropertiesHolder properties;

    private Map<String, String> testProperties;

    @PostConstruct
    protected void create() {
        testProperties = properties.getProperties();

        final ClassLoader classLoader = Thread.currentThread()
                .getContextClassLoader();

        ArrayList<ConfigSource> defaultSources = new ArrayList<>();
        defaultSources.addAll(propertiesSources(META_INF_MICROPROFILE_CONFIG_PROPERTIES, classLoader));
        defaultSources.addAll(propertiesSources(WEB_INF_MICROPROFILE_CONFIG_PROPERTIES, classLoader));
        defaultSources.add(this);

        testConfig = new SmallRyeConfigBuilder().addDefaultSources()
                .withSources(defaultSources.toArray(new ConfigSource[0]))
                .addDiscoveredConverters()
                .build();
    }

    /**
     * Loads the properties file at {@code location} from the file system and from the class path, in this order,
     * with the default ordinal, as the removed {@code PropertiesConfigSourceProvider(location, classLoader, true)} did.
     */
    private static List<ConfigSource> propertiesSources(String location, ClassLoader classLoader) {
        List<ConfigSource> sources = new ArrayList<>();
        sources.addAll(PropertiesConfigSourceLoader.inFileSystem(location, ConfigSource.DEFAULT_ORDINAL, classLoader));
        sources.addAll(PropertiesConfigSourceLoader.inClassPath(location, ConfigSource.DEFAULT_ORDINAL, classLoader));
        return sources;
    }

    @Override
    public Map<String, String> getProperties() {
        return testProperties;
    }

    @Override
    public Set<String> getPropertyNames() {
        return testProperties.keySet();
    }

    @Override
    public String getValue(String propertyName) {
        return testProperties.get(propertyName);
    }

    @Override
    public String getName() {
        return TEST_CONFIGURATION_NAME;
    }

    @Override
    public int getOrdinal() {
        return 10000;
    }
}
