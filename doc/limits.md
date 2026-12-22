# Limits

- **One test at a time.** All tests in a JVM share one container. If JUnit runs tests in parallel
  (`junit.jupiter.execution.parallel.enabled`), the second test fails with a `CdiTestException`. Use several JVMs
  instead, for example forks of Maven Surefire.
- **The test class is no bean.** There is no constructor injection, and `@PostConstruct` and `@PreDestroy` methods are
  not called; a test class with them fails. Parameters of test methods come from JUnit's parameter resolvers, not from
  CDI.
- **Dynamic tests.** All dynamic tests of one `@TestFactory` run within one test: they share the scopes, the mocks
  and the transaction.
- **Produced beans** cannot be replaced by a mock or a test implementation. A mock of one in a field, or given to
  `addMock`, fails the test with a `CdiTestException`; a mock created in the test method has no effect and is not
  reported. A `@GlobalTestImplementation` on a producer replaces them in all tests. Other beans that cannot be
  replaced are listed in [Mocks and test implementations](mocks.md).
- **Mocks of interfaces created in the test method** replace nothing and are not reported. Put the mock in a field,
  or give it to `addMock`.
- **Mockito** must be on the class path, also if you use another mocking framework. `cdi-test-core` brings it.
- **Persistence:** JTA units need Hibernate; a JTA unit with EclipseLink fails with a `CdiTestException`. The pool of
  a JTA unit has at most 20 connections. `@PersistenceContext` gives only transaction-scoped, synchronized
  persistence contexts without properties. EJBs get a scope, but no other EJB services.
- **`EntityManager` of a JTA unit outside of a transaction:** an application server gives each call a new
  persistence context. cdi-test keeps one per thread until the test ends, and clears it only after a JTA transaction
  on the thread in which the same unit was used (see [Persistence](persistence.md#injection)). Until then, entities
  that were read stay managed, and `find` returns them as they were read: it does not see changes made with plain
  JDBC, through another unit, on another thread, or in a transaction that did not use the unit. Call `clear()` to
  read again. Writes are refused only through the injected `EntityManager`; the object of `getDelegate()` or
  `unwrap()` is not checked.
- **Configuration:** a required property needs a value when the container starts, and objects that live longer than
  a test keep the values they read (see [Configuration](configuration.md)).
