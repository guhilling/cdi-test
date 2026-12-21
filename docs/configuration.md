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

- The values hold for one test.
- A value of the method wins over one of the class. Both win over `microprofile-config.properties`, system
  properties and environment variables.
- The values are set before the test instance and its beans are injected, so they also reach `@ConfigProperty`
  fields of the test class.
- Only the annotations of the test class itself and of the test method count, not those of a superclass or of the
  enclosing class of a `@Nested` class.
