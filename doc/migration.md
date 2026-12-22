# Migration to 6.0.0

What you may have to change when you move from cdi-test 5 to 6.0.0. All changes are in the
[release notes](../RELEASE-NOTES.md).

## Platform and dependencies

- 6.0.0 needs Java 17, Jakarta EE 11, JUnit 6 and Mockito 5 (see [Requirements](README.md#requirements)).
- The jars with the classifier `jakarta-ee-10` are gone. Remove `<classifier>jakarta-ee-10</classifier>` from your
  dependencies.
- cdi-test logs through SLF4J and no longer configures `java.util.logging`; the system property
  `junit.cdi.logconfig` is gone. Add an SLF4J binding to see its messages.
- JAXB, and `jakarta.persistence-api` through `cdi-test-core`, no longer come with cdi-test. Declare them if needed.

## Imports

- `de.hilling.junit.cdi.scope.InvocationTargetManager` is now `de.hilling.junit.cdi.InvocationTargetManager`.
- `de.hilling.junit.cdi.jee.jpa.DatabaseCleaner` is now `de.hilling.junit.cdi.jpa.DatabaseCleaner`.
- Classes for cdi-test's own use, among them `ContextControl`, `TestInformation` and `TestEntityResources`, moved to
  packages named `internal`. Do not use them; if you need one, open an issue. The release notes list all moved and
  removed classes.
- The generated `Immutable…` classes are gone. Use `TestEvent.Literal.of(…)`,
  `ActivatableTestImplementation.Literal.of(…)` or CDI's `AnnotationLiteral`.

## Tests

- A test class with `@PostConstruct` or `@PreDestroy` methods now fails; use `@BeforeEach` and `@AfterEach`.
  `TestEnvironment.getCdiInstance()` is deprecated; use `getTestInstance()`.
- A Mockito mock in a field now replaces the bean behind the field's type, also if the type is an interface or a
  superclass of the bean class. If a field holds a mock only as a value for objects the test creates itself, and the
  real bean is wanted, create the mock in the test method.
- [Mistakes in the set-up](mocks.md#set-up-mistakes-that-are-reported) of a test now fail it with a
  `CdiTestException` that says what to change.
- Tests that JUnit runs in parallel in one JVM now fail (see [Limits](limits.md)).

## Transactions and persistence

- `@Transactional` on a test is read as in Jakarta Transactions (see [Persistence](persistence.md#transactions)). A
  plain `@Transactional`, `REQUIRED` or `MANDATORY` now runs the test in a transaction. If you used it to switch the
  transaction off, write `@Transactional(TxType.NEVER)`. The annotation on the method wins over the one on the class.
- A test whose transaction is rolled back before it ends, for example by a timeout, now fails.
- JTA units with a JDBC URL get a connection pool of cdi-test; the pool settings of the provider no longer apply to
  them. If your tests have their own `jbossts-properties.xml`, add the
  [entries for these connections](persistence.md#connections-of-jta-units).
- JTA units with EclipseLink now fail with a `CdiTestException`. Use Hibernate, or a resource-local unit.
- Without a transaction, `persist`, `merge`, `remove`, `refresh`, `flush`, `lock` and `find` with a lock on the
  `EntityManager` of a JTA unit throw a `TransactionRequiredException`. Run such code in a transaction, or use a
  resource-local unit (see [Persistence](persistence.md#injection)).
- A `@PersistenceContext` with `type = EXTENDED`, `synchronization = UNSYNCHRONIZED` or `properties` now fails each
  test that injects it. Remove the option, set properties in `persistence.xml`, or create the `EntityManager`
  yourself (see [Persistence](persistence.md#injection)).

## Configuration

- `@ConfigPropertyValue` now reaches every way of reading the configuration, and the values of superclasses and of the
  enclosing classes of a `@Nested` test count. A test that passed because it read the file value can fail now.
- `META-INF/microprofile-config.properties` is read from the class path only, no longer from the working directory or
  from `WEB-INF/classes`.

## From cdi-test-jee to cdi-test-jpa

`cdi-test-jee` is removed. Use `cdi-test-jpa` with your JPA provider, as in step 4 of the [tutorial](tutorial.md).
There is no 6.x of `cdi-test-jee`; do not keep a 5.x module next to `cdi-test-core` 6. What is different (details in
[Persistence](persistence.md)):

- JTA (Narayana) is included. Each test runs in a JTA transaction, as `@Transactional` on the test decides (see
  above), and it is committed at the end, also if the test failed.
- `EntityManagerResourcesProvider` is gone. Inject with `@PersistenceContext` and `@PersistenceUnit`; for `@Inject`,
  write a producer field. `@PersistenceContext` is no longer turned into `@Inject`, so producers that served
  `@PersistenceContext` fields are no longer used.
- Resource-local units get no transaction per test.
- `DatabaseCleaner` runs when each test starts, for every unit that is injected somewhere. The `ConnectionWrapper`
  classes are gone. A cleaner that throws fails the test.

If you used `cdi-test-jpa` before, read its changes in the release notes.
