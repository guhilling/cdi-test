# Release notes

## 6.0.0 (not released yet)

6.0.0 is a clean-up release. It raises the platform, removes one module and changes several things that silently
went wrong before. Most projects need the changes under "What you have to do"; the
[migration guide](docs/migration.md) says how to make them.

### Requirements

- Java 17 or newer (built and tested on 17, 21 and 25).
- Jakarta EE 11: CDI 4.1 with Weld 6, Jakarta Persistence 3.2 with Hibernate 7 or EclipseLink 5.
- MicroProfile Config 3.1 with SmallRye Config 4.
- JUnit 6, Mockito 5.

Projects on Jakarta EE 9 or 10 stay on cdi-test 5.0.x.

### What you have to do

- **`cdi-test-jee` is removed.** Use `cdi-test-jpa`. The [migration guide](docs/migration.md) says what differs:
  JTA is included, `EntityManagerResourcesProvider` is gone, resource-local units get no transaction per test.
- **Changed imports:**
  - `de.hilling.junit.cdi.scope.InvocationTargetManager` → `de.hilling.junit.cdi.InvocationTargetManager`
  - `de.hilling.junit.cdi.jee.jpa.DatabaseCleaner` → `de.hilling.junit.cdi.jpa.DatabaseCleaner`
- **Logging:** cdi-test logs through SLF4J and no longer configures `java.util.logging`. Add an SLF4J backend to
  your tests if you want to see its messages.
- **Test classes:** the container now injects into the instance that JUnit creates. `@PostConstruct` and
  `@PreDestroy` methods of a test class no longer run; use `@BeforeEach` and `@AfterEach`. `@Nested` test classes
  work. `TestEnvironment.getCdiInstance()` is deprecated; it returns the test instance.
- **A mock of an interface or a superclass in a field replaces the bean behind it.** A Mockito mock in a field of
  the test (`@Mock`, `@Spy` or a field set to `mock(...)`) replaces the bean that `@Inject` of the field's type gets,
  also if the type is an interface or a superclass of the bean class; CDI qualifiers on the field count. Before, only
  a mock of the bean's own class had an effect. A test that keeps a mock of such a type in a field only to hand it to
  objects it creates itself now also replaces the bean; create that mock in the test method if the real bean is
  wanted. Mocks created in the test method stay as before: they replace only a bean of exactly their class.
- **Set-up mistakes are reported.** A test now fails with a `CdiTestException` that says what is wrong where a
  mistake was ignored before, for example: a mock in a field, or given to `addMock`, of a type that several beans have,
  of a bean from a producer, or of a bean that cannot be redirected; a test implementation that cannot take effect;
  `@PostConstruct` on a test class; a static `@Inject` field; two tests running at the same time in one JVM. Only mocks
  in fields and mocks given to `addMock` are checked, so a mock that is only a value is never reported. The list is in
  [Mocks and test implementations](docs/mocks.md).
- **Persistence (`cdi-test-jpa`):**
  - The injected `EntityManager` belongs to the JTA transaction, or to the thread if there is none. Its first-level
    cache is no longer shared between transactions or threads, and `close()` on it throws.
  - The database is cleaned when a test starts, for every persistence unit that is injected somewhere, not at the
    first use of an `EntityManager`. A `DatabaseCleaner` that throws fails the test.
  - One `EntityManagerFactory` per unit lives for the whole test run. A `create-drop` unit no longer gets a new
    schema for each test.
  - The cleaner gets its connection through `EntityManager.runWithConnection`; the `ConnectionWrapper` classes are
    gone. It always gets the connection with auto-commit off and must commit itself.
  - A JTA unit that names a JDBC URL (`jakarta.persistence.jdbc.url`, `javax.persistence.jdbc.url` or
    `hibernate.connection.url`) gets its connections from an Agroal pool of cdi-test that enlists them in the JTA
    transaction. Before, the provider's own pool did not enlist them, so a rollback kept the rows that had been
    flushed before (also by a query's auto-flush), and they were committed later. cdi-test reads URL, user, password
    and driver from `persistence.xml` and hands the pool to the provider as `jakarta.persistence.jtaDataSource`;
    Hibernate's pool settings (`hibernate.connection.pool_size` and others) no longer apply to such a unit. Outside of
    a transaction its connections are in auto-commit mode. A unit with a `jta-data-source`,
    `hibernate.connection.datasource` or `hibernate.connection.provider_class` keeps it.
  - JTA units with EclipseLink are not supported. cdi-test now refuses them with a `CdiTestException` that says what
    to do (use Hibernate, or a resource-local unit).
  - `@Transactional` on a test is read as in Jakarta Transactions. The annotation on the test method overrides the one
    on the class; before, the class won. `REQUIRED` (the default value) and `MANDATORY` now run the test in a
    transaction, like `REQUIRES_NEW` and a test without the annotation; before, only these two did. `SUPPORTS`,
    `NOT_SUPPORTED` and `NEVER` run it without one. For a `@Nested` test the enclosing classes count; before, they
    were ignored. If you used a plain `@Transactional` on a test to switch its transaction off, write
    `@Transactional(TxType.NEVER)`.
  - A test fails if its transaction was rolled back before the test ended without the test asking for it, for
    example because it timed out. Before, the test passed and the rolled back transaction stayed on the thread, so the
    next test failed. In any case no transaction stays associated with the thread after a test.
- **Configuration (`cdi-test-microprofile`):** the values of `@ConfigPropertyValue` are now part of SmallRye's own
  `Config`. Before, the module built a second `Config` that only some injection points used, and everything else
  silently got the value of the file. A test that passed for that wrong reason can fail now.
  - Every way to read the configuration sees the values: `@ConfigProperty` of any type (also `Short`, `Map`,
    `Supplier`, arrays and types with their own converter), `@Inject Config`, `@Inject SmallRyeConfig` and
    `ConfigProvider.getConfig()`.
  - `@ConfigPropertyValue` on a superclass of the test class and on the enclosing classes of a `@Nested` test now
    counts. Superclasses come first, outer classes before inner ones, the test method last; a later value wins.
  - The configuration in tests now works as in production: expressions like `${name}`, profiles
    (`mp.config.profile`), and `ConfigSource`, `ConfigSourceProvider` and interceptors registered in
    `META-INF/services` are active.
  - `META-INF/microprofile-config.properties` is read from the class path only, as MicroProfile Config defines it,
    no longer also from the working directory or from `WEB-INF/classes`.
  - The values are removed after the beans of a test are destroyed, so `@PreDestroy` methods still see them.
  - In tests, SmallRye does not cache the list of property names, because the names change with every test.
  - Still true: a required property needs a value when the container starts, for example in
    `src/test/resources/META-INF/microprofile-config.properties`. `@ConfigMapping` and `@ConfigProperties` objects
    keep the values of the container start, and beans that live longer than one test (`@Singleton`,
    `@TestSuiteScoped`) keep what they read when they were created. Application scoped beans are created again for
    every test, so they see the values of the current test.
- **Dependencies that no longer arrive through cdi-test:** JAXB (API and runtime), `jakarta.persistence-api` through
  `cdi-test-core`. Declare them yourself if you use them.

### Internal classes

Classes that only cdi-test itself uses moved into packages named `internal` and can change in any release. This
includes three classes that were public but not documented: `ContextControl`, `TestInformation` and
`TestEntityResources`. If you use one of them, please open an issue: the move will be reverted for classes that turn
out to be in use.

`TestScopedConfiguration` and `TestConfigProducer` of `cdi-test-microprofile` are removed. Read the values of a test
with `@Inject Config` or `ConfigProvider.getConfig()`.

The generated `Immutable…` classes (for example `ImmutableTestEvent`) are gone. Use `TestEvent.Literal.of(…)`,
`ActivatableTestImplementation.Literal.of(…)`, or CDI's `AnnotationLiteral` for the other annotations.

The artifact `de.hilling.junit.cdi:docs` is no longer published.

### New

- The jars work on the module path. Module names: `de.hilling.junit.cdi.api`, `de.hilling.junit.cdi.core`,
  `de.hilling.junit.cdi.jpa`, `de.hilling.junit.cdi.microprofile`.
- Several mocks of one type in a test are allowed.
- `InvocationTargetManager.addMock` and `removeMock` register replacements made by another mocking framework or
  written by hand (see [Extending cdi-test](docs/extending.md)). Like a mock in a field, `addMock`
  accepts an interface or a superclass of the bean class.
- More beans can be replaced by a mock or a test implementation: nested classes, classes whose name contains `$`, and
  classes without a public constructor, if they have a constructor without parameters or with `@Inject` that is not
  private. A class with a final method that is not public, but not private or static either, is no longer marked as
  replaceable, so the container can start.
- A mock in a field initializer, and a `@Mock` field when the `MockitoExtension` is registered before the
  `CdiTestJunitExtension`, now replace the bean. The order of the two extensions no longer matters for `@Mock` fields.
- `@ConfigPropertyValue` values are applied before the test class and its dependent beans are injected, and they
  reach every way of reading the configuration (see above).
- Database cleaning works with EclipseLink and with resource-local units.
- `cdi-test-jpa` brings [Agroal](https://agroal.github.io) 3.3 (`agroal-api`, `agroal-pool`, `agroal-narayana`) as the
  connection pool of JTA units. Its `jbossts-properties.xml` now also sets a node identifier and lets several such
  units take part in one transaction as last resources (`JTAEnvironmentBean.lastResourceOptimisationInterfaceClassName`
  = `org.jboss.tm.LastResource`, `CoreEnvironmentBean.allowMultipleLastResources` = `true`). If your tests bring their
  own `jbossts-properties.xml`, copy these entries.

### Fixed

- **Failures at the end of a test.** If a step at the end of a test fails, for example a commit in a `FINISHING`
  observer, the next test no longer gets the scopes, the `@TestScoped` beans and the mocks of the failed test. All
  steps run: every `FINISHING` and `FINISHED` observer is notified, also when one before it throws. The test fails
  with the first exception; later ones are attached to it as suppressed exceptions.
- **`@Nested` test classes:** test implementations injected into an enclosing class are active in the nested tests
  too. If a nested class injects another test implementation of the same bean, the one of the nested class is used.
- **Producers:** several `@TestScoped` or `@TestSuiteScoped` producers in one class each get their own object. Before,
  they shared one, so an injection point could get the object of another producer.
- **`cdi-test-annotations.properties`** is read as a properties file: blank lines, `#` and `!` comments, spaces and
  `=` as well as `:` between the names work. Before, a blank line stopped the container from starting. The original
  annotation stays; the replacement is added. The members of a replacement annotation return their default values
  instead of `null`.
