# Release notes

## 6.0.0 (2026-12-22)

6.0.0 raises the platform, removes `cdi-test-jee` and changes several things that silently went wrong before. The
changes are against 5.0.2. The [migration guide](doc/migration.md) says how to make the changes under "What you have
to do".

### Requirements

- Java 17 or newer (tested on 17, 21 and 25).
- Jakarta EE 11: CDI 4.1 with Weld 6; Jakarta Persistence 3.2 with Hibernate 7, or with EclipseLink 5 for
  resource-local units only.
- MicroProfile Config 3.1 with SmallRye Config 4.
- JUnit 6, Mockito 5.
- Projects on Jakarta EE 10 stay on cdi-test 5.0.x, projects on Jakarta EE 9 on 4.x.
- To release cdi-test itself: Maven 3.9.2 or newer (the `release` profile checks it).

### What you have to do

- **Artifacts:**
  - `cdi-test-jee` is removed; use `cdi-test-jpa` (see [From cdi-test-jee to cdi-test-jpa](doc/migration.md#from-cdi-test-jee-to-cdi-test-jpa)).
    There is no 6.x of it; do not keep a 5.x module next to `cdi-test-core` 6.
  - The jars with the classifier `jakarta-ee-10` are no longer published. Remove
    `<classifier>jakarta-ee-10</classifier>` from your dependencies.
  - No longer published either: `docs`, `integration-tests`, `test-core`, `test-jpa`, `test-jee`, `test-jsf-war` and
    `test-microprofile`. Their old versions stay on Maven Central.
- **Imports:**
  - `de.hilling.junit.cdi.scope.InvocationTargetManager` → `de.hilling.junit.cdi.InvocationTargetManager`
  - `de.hilling.junit.cdi.jee.jpa.DatabaseCleaner` → `de.hilling.junit.cdi.jpa.DatabaseCleaner`
  - The generated `Immutable…` classes are gone: `ImmutableTestEvent` → `TestEvent.Literal.of(…)`, likewise
    `ActivatableTestImplementation.Literal.of(…)`; use CDI's `AnnotationLiteral` for the other annotations.
  - Many classes moved to `internal` packages or were removed, see [Internal classes](#internal-classes).
- **Logging:** cdi-test logs through SLF4J and no longer configures `java.util.logging`. `LoggerConfigurator`,
  `UserLogger`, its `logging.properties`, the system property `junit.cdi.logconfig` and the logger
  `de.hilling.cdi-test` are gone; loggers are named after their classes. Add an SLF4J binding to see the messages.
- **Dependencies that no longer come through cdi-test:** JAXB (API and runtime, through `cdi-test-jpa`) and
  `jakarta.persistence-api` (through `cdi-test-core`). Declare them if you use them.
- **Removed members:** `TestEnvironment.setCdiInstance`; `ContextControlWrapper.hasNormalScope` and `addServices`
  (`addServices` had no effect: the container had started already). `TestEnvironment.getCdiInstance()` is deprecated
  and returns the test instance: use `getTestInstance()`.
- **Test classes:** a test class with a `@PostConstruct` or `@PreDestroy` method now fails with a `CdiTestException`.
  Before, they were called. Use `@BeforeEach` and `@AfterEach`.
- **Mocks in fields of an interface or a superclass now replace the bean behind it.** A Mockito mock in a field of
  the test (`@Mock`, `@Spy` or a field set to `mock(…)`) replaces the bean that `@Inject` of the field's type gets,
  with the qualifiers of the field. Before, only a mock of the bean's own class had an effect. If a field holds such a
  mock only as a value for objects the test creates itself, and the test needs the real bean, create the mock in the
  test method. Mocks created in the test method still replace only a bean of exactly their class.
- **Set-up mistakes fail the test** with a `CdiTestException` that says what to change, where they were ignored
  before: a mock in a field, or given to `addMock`, that cannot replace a bean (several beans have its type, the bean
  comes from a producer, its class cannot be intercepted, or the test also activates a test implementation for it); a
  test implementation that names no class, an interface, or a class without a bean that can be intercepted; two test
  implementations of one bean; a static `@Inject` field or method; a field with an annotation turned into `@Inject`
  that was not injected; two tests running at the same time in one JVM (parallel execution). Mocks created in the test
  method are never reported. The list is in [Mocks and test implementations](doc/mocks.md#set-up-mistakes-that-are-reported).
- **`@Transactional` on a test (`cdi-test-jpa`) is read as in Jakarta Transactions.**
  - `REQUIRED` (the default value) and `MANDATORY` now run the test in a transaction, like `REQUIRES_NEW` and a test
    without the annotation. `SUPPORTS`, `NOT_SUPPORTED` and `NEVER` run it without one. Before, any value but
    `REQUIRES_NEW` meant no transaction: replace a plain `@Transactional` that switched it off by
    `@Transactional(TxType.NEVER)`. A test in the transaction of cdi-test cannot begin its own.
  - The annotation on the test method wins over the one on the class; before, the class won. For a `@Nested` test the
    enclosing classes count, the innermost first; before, they were ignored.
- **JTA units (`cdi-test-jpa`):**
  - A JTA unit with a JDBC URL in `persistence.xml` gets its connections from a pool of cdi-test (see "Behaviour
    changes"). The pool settings of the provider, such as `hibernate.connection.pool_size`, no longer apply to it.
  - If your tests bring their own `jbossts-properties.xml`, copy the new entries of the one in `cdi-test-jpa` (see
    [Persistence](doc/persistence.md#connections-of-jta-units)).
  - JTA units with EclipseLink do not work, because cdi-test cannot connect EclipseLink to the transaction manager.
    They are now refused with a `CdiTestException` when the first test uses them. Use Hibernate, or make the unit
    resource-local.
  - Without a transaction, `persist`, `merge`, `remove`, `refresh`, `flush`, `lock` and `find` with a lock on the
    injected `EntityManager` of a JTA unit throw a `TransactionRequiredException`. Before, nothing said so, and the
    change was lost if no later transaction of the test used the `EntityManager`. Run such code in a transaction
    (remove `@Transactional(NEVER)`, `SUPPORTS` or `NOT_SUPPORTED` from the test, call a `@Transactional` bean or
    begin a `UserTransaction`), or use a resource-local unit.
- **`@PersistenceContext` options (`cdi-test-jpa`):** an injection point with `type = EXTENDED`,
  `synchronization = UNSYNCHRONIZED` or `properties` now fails each test that injects it with a `CdiTestException`
  naming the class and the field. Before, the options were ignored, and the test got a transaction-scoped, synchronized
  `EntityManager` without the properties. Remove the option, set properties in `persistence.xml`, or create the
  `EntityManager` yourself from the `EntityManagerFactory` (see [Persistence](doc/persistence.md#injection)).
- **Configuration (`cdi-test-microprofile`):** the values of `@ConfigPropertyValue` now reach every way of reading the
  configuration (see "Behaviour changes"). A test that passed because it got the value of the file can fail now.
  `META-INF/microprofile-config.properties` is read from the class path only, no longer from the working directory or
  from `WEB-INF/classes`.

### Behaviour changes

- **Test classes:** the container injects into the instance that JUnit creates. Before, it created a second instance
  and copied the injected fields. So the constructor and the field initializers run once per test instead of twice,
  `@Inject` methods are called, `@Dependent` beans injected into a test are destroyed after each test (their
  `@PreDestroy` methods run), and `@Nested` test classes work, with their enclosing instances injected too.
- **Mocks:**
  - Mocks in fields are read right before the test method, after the `@BeforeEach` methods, also from the enclosing
    instances of a `@Nested` test. So a mock in a field initializer, and a `@Mock` field with `MockitoExtension`
    registered before `CdiTestJunitExtension`, now replace the bean, from the test method on.
  - Several mocks of one type in a test are allowed; before, the second one failed the test with "mock … already in
    set". A call of the bean of that class then fails with a `CdiTestException`, because cdi-test cannot tell which
    mock is meant.
- **`EntityManager` (`cdi-test-jpa`):** the injected `EntityManager` belongs to the JTA transaction, or to the thread
  if there is none. Its first-level cache is no longer shared between transactions or threads. For a JTA unit, the
  `EntityManager` of a thread is cleared after each JTA transaction on that thread in which the unit was used, and it
  refuses writes (see "What you have to do"). An application server would give a new one for each call outside of a
  transaction; see [Limits](doc/limits.md). `close()` on it throws an `IllegalStateException`. One
  `EntityManagerFactory` per unit lives for the whole run, so a `create-drop` unit no longer gets a new schema for
  each test. Its shared cache (EclipseLink's object cache, Hibernate's second-level cache) is emptied after each
  database cleaning, so it does not return deleted entities.
- **Database cleaning:** the `DatabaseCleaner` runs when each test starts, before its transaction, for every unit that
  is injected somewhere; before, at the first use of an `EntityManager`, maybe in the middle of a test. It gets the
  connection through `EntityManager.runWithConnection`, always with auto-commit off, and must commit itself. The
  `ConnectionWrapper` classes are gone. A cleaner that throws fails the test with a `CdiTestException` naming the unit.
- **Connections of JTA units:** a JTA unit that names a JDBC URL (`jakarta.persistence.jdbc.url`,
  `javax.persistence.jdbc.url` or `hibernate.connection.url`) gets its connections from an
  [Agroal](https://agroal.github.io) pool of cdi-test with at most 20 connections, enlisted in the JTA transaction.
  Before, the provider's own pool did not enlist them, so a rollback kept rows that had been flushed before (also by a
  query's auto-flush), and they were committed later (#694). cdi-test reads URL, user, password and driver from
  `persistence.xml`. Outside of a transaction the connections are in auto-commit mode. A unit with a
  `jta-data-source`, `jakarta.persistence.jtaDataSource`, `hibernate.connection.datasource` or
  `hibernate.connection.provider_class` keeps its own connections.
- **End of the test transaction:** a test fails if its transaction was rolled back before the test ended without the
  test asking for it, for example because it timed out. Before, the test passed and the transaction stayed on the
  thread, so the next test failed. No transaction stays associated with the thread after a test. The INFO lines "TX
  initialized" and "TX destroyed" are gone.
- **Configuration (`cdi-test-microprofile`):** the values of `@ConfigPropertyValue` are a source of SmallRye's own
  `Config` (ordinal 10000). Before, the module built a second `Config` that only some injection points used.
  - Every way to read the configuration sees them: `@ConfigProperty` of any type (also `Short`, `Map`, `Supplier`,
    arrays and types with their own converter), `@Inject Config`, `@Inject SmallRyeConfig` and
    `ConfigProvider.getConfig()`.
  - Values on a superclass of the test class and on the enclosing classes of a `@Nested` test count: superclasses
    first, outer classes before inner ones, the test method last; a later value wins.
  - Tests use the configuration as in production: expressions like `${name}`, profiles (`mp.config.profile`), and
    sources, converters and interceptors registered in `META-INF/services`.
  - The values are set before the test instances are injected and removed after the beans of the test are destroyed,
    so `@PreDestroy` methods still see them. `@Inject @ConfigProperty` outside of a test, for example in an observer
    of the container start, gets the value of the file.
  - What stays: a required property needs a value when the container starts. `@ConfigMapping` and
    `@ConfigProperties` objects keep the values of the container start, and beans that live longer than one test
    (`@Singleton`, `@TestSuiteScoped`) keep what they read when they were created.
- **New transitive dependencies:** `slf4j-api` (core and jpa); in `cdi-test-jpa` Agroal 3.3 (`agroal-api`,
  `agroal-pool`, `agroal-narayana`) and Narayana 7.3 instead of 7.0. Narayana comes once, as the jars `cdi`, `jta`,
  `arjuna` and `common`; the jar `narayana-jta` is gone, which held the same classes a second time and brought
  Infinispan, JGroups, RxJava, Jackson and Caffeine. Narayana needs Infinispan only for an object store that cdi-test
  does not configure (`InfinispanSlots`). If you use Narayana's JDBC driver, JMS integration or TXOJ, which were only
  in `narayana-jta`, declare `org.jboss.narayana.jta:jdbc`, `org.jboss.narayana.jta:jms` or
  `org.jboss.narayana.arjunacore:txoj`.

### New

- `InvocationTargetManager.addMock` and `removeMock` register replacements made by another mocking framework or
  written by hand (see [Extending cdi-test](doc/extending.md#another-mocking-framework)). Like a mock in a field,
  `addMock` accepts an interface or a superclass of the bean class. It throws a `CdiTestException` if no test runs or
  the mock cannot replace a bean, and an `IllegalArgumentException` if the object is no instance of the type.
- More beans can be replaced by a mock or a test implementation: nested classes, classes whose name contains `$`, and
  classes without a public constructor, if they have a constructor without parameters or with `@Inject` that is not
  private.
- Database cleaning works with EclipseLink (resource-local units).
- Several JTA units with a JDBC URL can take part in one transaction.
- Each jar has an `Automatic-Module-Name` (`de.hilling.junit.cdi.api`, `de.hilling.junit.cdi.core`,
  `de.hilling.junit.cdi.jpa`, `de.hilling.junit.cdi.microprofile`), and no package is in more than one jar.
  `cdi-test-jpa` no longer brings `infinispan-core`, which cannot be an automatic module. Running tests on the module
  path is not tested.
- The documentation at [cdi-test.hilling.de](https://cdi-test.hilling.de) is rewritten, with a [tutorial](doc/tutorial.md);
  every Java example on it is a test in the build.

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
- **`@ConfigPropertyValue`** is applied before the test instance and its dependent beans are injected (#233). Before,
  their fields kept the value of the file.
- **Final methods:** a bean class with a final method that is not public, but not private or static either, is no
  longer marked as replaceable, so the container can start.
- **`@Transactional` on a test:** the class annotation no longer wins over the method annotation (#693, see above).
- **Rollback after flush** of JTA units with a JDBC URL (#694, see above).

### Internal classes

Classes that only cdi-test itself uses moved into packages named `internal` and can change in any release. If you use
one of them, please open an issue: the move will be reverted for classes that turn out to be in use.

- Moved, all public in 5.0.2: from `cdi-test-core` `ContextControl`, `WeldContextControl`, `LifecycleNotifier`,
  `CallRedirectionInterceptor`, `Replaceable`, `TestInformation`, `TestScopeExtension`, `ReflectionsUtils`,
  `AnnotationReplacementBuilder`, `AnnotationReplacementHolder`, `AbstractScopeContext`, `CustomScopeContextHolder`,
  `CustomScopeInstance`, `ScopeContextHolder`, `TestContext` and `TestSuiteContext` (now below
  `de.hilling.junit.cdi.internal`); from `cdi-test-jpa` `TestEntityResources`, `TestJpaInjectionServices` and
  `TestTransactionServices` (now below `de.hilling.junit.cdi.jpa.internal`); from `cdi-test-microprofile`
  `TestConfigListener` (now in `de.hilling.junit.cdi.microprofile.internal`).
- Removed: `LoggerConfigurator` and `UserLogger` (core); `ConnectionWrapper`, `HibernateConnectionWrapper`,
  `EntityManagerResourceFactory`, `EntityManagerFactoryResourceFactory` and `TestTransactionObserver` (jpa);
  `DummyConfigSource`, `TestScopedConfiguration`, `TestConfigProducer` and `TestPropertiesHolder` (microprofile; read
  the values of a test with `@Inject Config` or `ConfigProvider.getConfig()`); all classes of `cdi-test-jee`.
- Public for cdi-test's own use, do not call them: `InvocationTargetManager.mock`, `isMockEnabled` (package-private
  before) and `addMocksInFields`; `ContextControlWrapper.inject` and `getInjectionPoints`;
  `CdiTestJunitExtension.beforeTestExecution`. The constructor of `InvocationTargetManager` takes a third, internal
  parameter; let the container create it.

### Since 6.0.0-RC1

- With a single JTA unit that gets a pool of cdi-test, Narayana no longer warns that several "last resources" are
  allowed (ARJUNA012142, ARJUNA012139). cdi-test now allows several only if `persistence.xml` has more than one such
  unit, and no longer in its `jbossts-properties.xml` (#712; see
  [Persistence](doc/persistence.md#connections-of-jta-units)). If your tests bring their own
  `jbossts-properties.xml` and you copied the entries of RC1, you can remove `allowMultipleLastResources` and
  `disableMultipleLastResourcesWarning` from it.
