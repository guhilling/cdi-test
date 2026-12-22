# Life cycle and scopes

## The container

cdi-test starts one Weld container per JVM at the first test and keeps it until the JVM ends. It holds the beans of
all archives on the class path with a `META-INF/beans.xml`. All tests share it, so they cannot run at the same time
(see [Limits](limits.md)).

## One test

JUnit creates the test instance. Then, for each test, also each run of a `@ParameterizedTest`:

1. cdi-test fires the event `STARTING` and starts the scopes of the test.
2. It injects the test instance, for a `@Nested` class also the enclosing instances.
3. It activates the [test implementations](mocks.md#test-implementations) of the test class, for a `@Nested` class
   also those of the enclosing classes, and fires `STARTED`. With `cdi-test-jpa`, the database is cleaned and a transaction
   begins.
4. JUnit runs the `@BeforeEach` methods.
5. The [mocks in the fields](mocks.md#mockito-mocks) of the test instances replace their beans.
6. JUnit runs the test and the `@AfterEach` methods. All can use the injected beans.
7. cdi-test fires `FINISHING`, forgets the mocks of the test, destroys the `@Dependent` beans of the test instances,
   ends the scopes and fires `FINISHED`.

Step 7 runs completely, also when a part of it fails, for example a commit in an observer of `FINISHING`: every
observer is notified and every scope is ended, so the next test starts clean. The test then fails with the first
exception; later ones are attached to it as suppressed exceptions.

[Extending cdi-test](extending.md) shows how to observe the events.

## Scopes

| Scope                                                                           | One instance for            |
|---------------------------------------------------------------------------------|-----------------------------|
| `@ApplicationScoped`, `@SessionScoped`, `@RequestScoped`, `@ConversationScoped` | one test                    |
| `@TestScoped`                                                                   | one test                    |
| `@TestSuiteScoped`                                                              | all tests in the JVM        |
| `@Dependent`                                                                    | each bean it is injected in |

`@TestScoped` and `@TestSuiteScoped` (package `de.hilling.junit.cdi.scope`) are for beans in your test sources;
`@TestSuiteScoped` suits things that are expensive to create. Producer methods and fields can have these scopes too;
each producer has its own instance.

## The test class

- `@Inject` fields and methods are injected before each test, also with `@TestInstance(Lifecycle.PER_CLASS)`.
  The constructor of the test class runs once per test instance, as JUnit creates it.
- Constructor injection is not possible. A test class with `@PostConstruct` or `@PreDestroy` methods fails with a
  `CdiTestException`; use `@BeforeEach` and `@AfterEach`.
- `TestEnvironment` (package `de.hilling.junit.cdi`) tells the class, method, display name and instance of the
  running test.
