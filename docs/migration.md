# Migration to 6.0.0

What you may have to change when you move from cdi-test 5 to 6.0.0. All changes are in the
[release notes](https://github.com/guhilling/cdi-test/blob/main/RELEASE-NOTES.md).

## Platform

6.0.0 needs Java 17, Jakarta EE 11, JUnit 6 and Mockito 5 (see [Requirements](index.md)).

## Imports

- `de.hilling.junit.cdi.scope.InvocationTargetManager` is now `de.hilling.junit.cdi.InvocationTargetManager`.
- `de.hilling.junit.cdi.jee.jpa.DatabaseCleaner` is now `de.hilling.junit.cdi.jpa.DatabaseCleaner`.
- Classes for cdi-test's own use, among them `ContextControl`, `TestInformation`, `TestEntityResources` and
  `TestScopedConfiguration`, moved to packages named `internal`. Do not use them; if you need one, open an issue.
- The generated `Immutable…` classes are gone. Use `TestEvent.Literal.of(…)`,
  `ActivatableTestImplementation.Literal.of(…)` or CDI's `AnnotationLiteral`.

## Tests

- `@PostConstruct` and `@PreDestroy` methods of a test class no longer run; use `@BeforeEach` and `@AfterEach`.
  `TestEnvironment.getCdiInstance()` is deprecated; use `getTestInstance()`.
- [Mistakes in the set-up](mocks.md) of a test now fail it with a `CdiTestException` that says what to change.
- Tests that JUnit runs in parallel in one JVM now fail (see [Limits](limits.md)).

## Logging and dependencies

- cdi-test logs through SLF4J and no longer configures `java.util.logging`. Add an SLF4J binding to see its messages.
- JAXB, and `jakarta.persistence-api` through `cdi-test-core`, no longer come with cdi-test. Declare them if needed.

## From cdi-test-jee to cdi-test-jpa

`cdi-test-jee` is removed. Use `cdi-test-jpa` with your JPA provider, as in step 4 of the [tutorial](tutorial.md).
What is different (details in [Persistence](persistence.md)):

- JTA (Narayana) is included. Each test runs in a JTA transaction unless it has `@Transactional(TxType.NEVER)`.
- `EntityManagerResourcesProvider` is gone. Inject with `@PersistenceContext` and `@PersistenceUnit`; for `@Inject`,
  write a producer field. `@PersistenceContext` is no longer turned into `@Inject`, so producers that served
  `@PersistenceContext` fields are no longer used.
- Resource-local units get no transaction per test.
- `DatabaseCleaner` runs when each test starts, for every unit that is injected somewhere. The `ConnectionWrapper`
  classes are gone. A cleaner that throws fails the test.

If you used `cdi-test-jpa` before, read its changes in the release notes.
