# Life cycle and scopes

## The container

cdi-test starts one Weld container per JVM at the first test and keeps it until the JVM ends. It holds the beans of
all archives on the class path with a `META-INF/beans.xml`. All tests share it, so they cannot run at the same time
(see [Limits](limits.md)).

## One test

JUnit creates the test instance. Then, for each test, also each run of a `@ParameterizedTest`:

1. cdi-test fires the event `STARTING` and starts the scopes of the test.
2. It injects the test instance, for a `@Nested` class also the enclosing instances.
3. It activates the [test implementations](mocks.md) of the test class and fires `STARTED`. With `cdi-test-jpa`, the
   database is cleaned and a transaction begins.
4. JUnit runs the `@BeforeEach` methods, the test and the `@AfterEach` methods. All can use the injected beans.
5. cdi-test fires `FINISHING`, forgets the mocks of the test, destroys the `@Dependent` beans of the test instance,
   ends the scopes and fires `FINISHED`.

[Extending cdi-test](extending.md) shows how to observe the events.

## Scopes

| Scope                                                                           | One instance for            |
|---------------------------------------------------------------------------------|-----------------------------|
| `@ApplicationScoped`, `@SessionScoped`, `@RequestScoped`, `@ConversationScoped` | one test                    |
| `@TestScoped`                                                                   | one test                    |
| `@TestSuiteScoped`                                                              | all tests in the JVM        |
| `@Dependent`                                                                    | each bean it is injected in |

`@TestScoped` and `@TestSuiteScoped` (package `de.hilling.junit.cdi.scope`) are for beans in your test sources;
`@TestSuiteScoped` suits things that are expensive to create.

## The test class

- `@Inject` fields and methods are injected before each test, also with `@TestInstance(Lifecycle.PER_CLASS)`.
- Constructor injection is not possible, and `@PostConstruct` and `@PreDestroy` methods are not called; use
  `@BeforeEach` and `@AfterEach`.
- `TestEnvironment` (package `de.hilling.junit.cdi`) tells the class, method, display name and instance of the
  running test.
