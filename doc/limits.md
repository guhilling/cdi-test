# Limits

- **One test at a time.** All tests in a JVM share one container. If JUnit runs tests in parallel
  (`junit.jupiter.execution.parallel.enabled`), the second test fails with a `CdiTestException`. Use several JVMs
  instead, for example forks of Maven Surefire.
- **The test class is no bean.** There is no constructor injection, and `@PostConstruct` and `@PreDestroy` methods are
  not called. Parameters of test methods come from JUnit's parameter resolvers, not from CDI.
- **Dynamic tests.** All dynamic tests of one `@TestFactory` run within one test: they share the scopes, the mocks
  and the transaction.
- **Produced beans** cannot be replaced by a mock or a test implementation, and cdi-test does not report the attempt.
  A `@GlobalTestImplementation` on a producer replaces them in all tests. Other beans that cannot be replaced are
  listed in [Mocks and test implementations](mocks.md).
- **Mockito** must be on the class path, also if you use another mocking framework. `cdi-test-core` brings it.
- **Persistence:** JTA units with EclipseLink are not supported. EJBs get a scope, but no other EJB services.
- **Configuration:** `@ConfigPropertyValue` on a superclass or on an enclosing class is ignored.
