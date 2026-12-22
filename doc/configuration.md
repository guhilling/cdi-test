# Configuration with cdi-test-microprofile

`cdi-test-microprofile` sets MicroProfile Config values for single tests. Add it in test scope. It brings SmallRye
Config; the API `microprofile-config-api` comes from your project.

A bean of the application has these fields:

<!-- snippet: integration-tests/docs-examples/src/main/java/de/hilling/junit/cdi/docs/configuration/MailSettings.java#fields -->
```java
@Inject
@ConfigProperty(name = "mail.sender")
private String sender;

@Inject
@ConfigProperty(name = "mail.retries")
private Integer retries;
```

The application sets the values in `src/main/resources/META-INF/microprofile-config.properties`:

<!-- snippet: integration-tests/docs-examples/src/main/resources/META-INF/microprofile-config.properties -->
```properties
mail.sender=noreply@example.com
mail.retries=3
```

`@ConfigPropertyValue` (package `de.hilling.junit.cdi.microprofile`) on the test class or on a test method sets
values for the tests:

<!-- snippet: integration-tests/docs-examples/src/test/java/de/hilling/junit/cdi/docs/configuration/MailSettingsTest.java#class -->
```java
@ExtendWith(CdiTestJunitExtension.class)
@ConfigPropertyValue(name = "mail.sender", value = "test@example.com")
class MailSettingsTest {

    @Inject
    private MailSettings settings;

    @Test
    void valueOfTheClass() {
        assertEquals("test@example.com", settings.getSender());
        assertEquals(3, settings.getRetries());
    }

    @Test
    @ConfigPropertyValue(name = "mail.sender", value = "other@example.com")
    @ConfigPropertyValue(name = "mail.retries", value = "0")
    void valuesOfTheMethod() {
        assertEquals("other@example.com", settings.getSender());
        assertEquals(0, settings.getRetries());
    }
}
```

The rules:

- The values are a source of the application's own configuration (SmallRye Config) with ordinal 10000. They win over
  `microprofile-config.properties`, system properties and environment variables, and everything sees them:
  `@ConfigProperty` of any type, `@Inject Config`, `ConfigProvider.getConfig()` and expressions like `${name}`.
- The values hold for one test. They are set before the test instances and their beans are injected, so they also
  reach `@ConfigProperty` fields of the test class, and they are removed after the beans of the test are destroyed.
- Values come from the superclasses of the test class first, then from the test class; for a `@Nested` test from the
  enclosing classes first, the outermost first; the test method comes last. A later value for the same name wins.
  Annotations on interfaces do not count.

A base class and a `@Nested` class:

<!-- snippet: integration-tests/docs-examples/src/test/java/de/hilling/junit/cdi/docs/configuration/ConfigBaseTest.java#class -->
```java
@ExtendWith(CdiTestJunitExtension.class)
@ConfigPropertyValue(name = "mail.sender", value = "base@example.com")
abstract class ConfigBaseTest {
}
```

<!-- snippet: integration-tests/docs-examples/src/test/java/de/hilling/junit/cdi/docs/configuration/InheritedConfigPropertyValueTest.java#class -->
```java
@ConfigPropertyValue(name = "mail.retries", value = "5")
class InheritedConfigPropertyValueTest extends ConfigBaseTest {

    @Inject
    private MailSettings settings;

    @Test
    void valuesOfTheSuperclassAndTheClass() {
        assertEquals("base@example.com", settings.getSender());
        assertEquals(5, settings.getRetries());
    }

    @Nested
    @ConfigPropertyValue(name = "mail.sender", value = "inner@example.com")
    class Inner {

        @Test
        void valuesOfTheEnclosingClassCount() {
            assertEquals("inner@example.com", settings.getSender());
            assertEquals(5, settings.getRetries());
            assertEquals("inner@example.com", ConfigProvider.getConfig().getValue("mail.sender", String.class));
        }
    }
}
```

What the annotation cannot change:

- A required property (no `defaultValue`, not `Optional`) needs a value when the container starts, because SmallRye
  checks every injection point before any test runs. Put a value into
  `src/test/resources/META-INF/microprofile-config.properties`.
- A value read once stays as long as the object that read it. Application scoped beans are created again for every
  test, so they see the values of the current test. Beans that live longer, such as `@Singleton` and
  `@TestSuiteScoped` beans, keep what they read when they were created; let them read the value when they need it,
  for example through `Config`.
- `@ConfigMapping` and `@ConfigProperties` objects are created when the container starts and keep the values of that
  moment.
