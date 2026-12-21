package de.hilling.junit.cdi.testing;

import static java.util.stream.Collectors.joining;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import java.io.IOException;
import java.lang.module.Configuration;
import java.lang.module.ModuleFinder;
import java.lang.module.ModuleReference;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;
import java.util.stream.Collectors;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Checks the published jars together, as a user who puts them on the module path gets them.
 * <p>
 * The jars come from the build: Maven passes their paths as system properties (see the pom of this module). When the
 * build did not package them, for example with {@code mvn test} on a clean tree, the tests are skipped.
 * </p>
 */
@DisplayName("The published jars on the module path")
class ModulePathTest {

    /** artifactId of each published jar, and the module name it must have. */
    private static final Map<String, String> MODULE_NAMES = new LinkedHashMap<>();

    static {
        MODULE_NAMES.put("cdi-test-api", "de.hilling.junit.cdi.api");
        MODULE_NAMES.put("cdi-test-core", "de.hilling.junit.cdi.core");
        MODULE_NAMES.put("cdi-test-jpa", "de.hilling.junit.cdi.jpa");
        MODULE_NAMES.put("cdi-test-microprofile", "de.hilling.junit.cdi.microprofile");
    }

    @Test
    @DisplayName("have no package in more than one jar")
    void noSplitPackages() throws IOException {
        Map<String, Set<String>> jarsByPackage = new TreeMap<>();
        for (String artifactId : MODULE_NAMES.keySet()) {
            for (String pkg : packagesIn(jar(artifactId))) {
                jarsByPackage.computeIfAbsent(pkg, p -> new TreeSet<>()).add(artifactId);
            }
        }
        String split = jarsByPackage.entrySet().stream()
                                    .filter(entry -> entry.getValue().size() > 1)
                                    .map(entry -> entry.getKey() + " in " + entry.getValue())
                                    .collect(joining(", "));
        assertEquals("", split, "packages in more than one jar");
    }

    @Test
    @DisplayName("can be resolved together, as the JVM does at start")
    void resolveTogether() {
        ModuleFinder finder = ModuleFinder.of(MODULE_NAMES.keySet().stream().map(ModulePathTest::jar).toArray(Path[]::new));
        Set<String> names = finder.findAll().stream()
                                  .map(reference -> reference.descriptor().name())
                                  .collect(Collectors.toSet());

        Configuration configuration = ModuleLayer.boot().configuration().resolve(finder, ModuleFinder.of(), names);

        assertEquals(names, configuration.modules().stream().map(module -> module.name()).collect(Collectors.toSet()));
    }

    @Test
    @DisplayName("have a stable module name, given in the manifest")
    void automaticModuleNames() throws IOException {
        for (Map.Entry<String, String> entry : MODULE_NAMES.entrySet()) {
            Path jar = jar(entry.getKey());
            try (JarFile jarFile = new JarFile(jar.toFile())) {
                assertEquals(entry.getValue(),
                             jarFile.getManifest().getMainAttributes().getValue("Automatic-Module-Name"),
                             "Automatic-Module-Name of " + jar.getFileName());
            }
            Set<ModuleReference> modules = ModuleFinder.of(jar).findAll();
            assertEquals(1, modules.size());
            assertEquals(entry.getValue(), modules.iterator().next().descriptor().name());
        }
    }

    private static Set<String> packagesIn(Path jar) throws IOException {
        try (JarFile jarFile = new JarFile(jar.toFile())) {
            Set<String> packages = jarFile.stream()
                                          .map(JarEntry::getName)
                                          .filter(name -> name.endsWith(".class") && !name.startsWith("META-INF/"))
                                          .filter(name -> name.contains("/"))
                                          .map(name -> name.substring(0, name.lastIndexOf('/')).replace('/', '.'))
                                          .collect(Collectors.toCollection(TreeSet::new));
            assertTrue(!packages.isEmpty(), "no classes in " + jar);
            return packages;
        }
    }

    /**
     * The jar of the given artifact. If the build gave the classes folder instead, because it did not package the
     * artifact in this run, the jar next to it is used, if there is one.
     */
    private static Path jar(String artifactId) {
        String location = System.getProperty("cdi-test.artifact." + artifactId);
        assumeTrue(location != null && !location.startsWith("${"), "run by Maven: no location given for " + artifactId);
        Path path = Path.of(location);
        if (Files.isDirectory(path)) {
            path = path.resolveSibling(artifactId + "-" + System.getProperty("cdi-test.version") + ".jar");
        }
        assumeTrue(Files.isRegularFile(path), "jar not built yet, run mvn package first: " + path);
        return path;
    }
}
