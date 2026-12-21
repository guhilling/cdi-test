# cdi-test

cdi-test is a JUnit extension for testing CDI beans. It starts one CDI container (Weld) for all tests and injects
beans into the test classes. In each test you can replace beans by Mockito mocks or by test implementations, without
changing the code of the application.

## When to use it

For many fast unit and component tests of a CDI or Jakarta EE application, with its real beans, some replaced.
[Weld JUnit](https://github.com/weld/weld-testing) instead starts a new container for each test with the beans you
list; [Arquillian](https://arquillian.org) deploys a test archive to an application server.

## Requirements

- Java 17 or newer.
- Jakarta EE 11: CDI 4.1 with Weld 6. For persistence: Jakarta Persistence 3.2 with Hibernate 7 or EclipseLink 5.
- JUnit 6 and Mockito 5.
- For configuration: MicroProfile Config 3.1.

Projects on Jakarta EE 9 or 10 stay on cdi-test 5.0.x.

## Dependency

<!-- unchecked -->
```xml
<dependency>
    <groupId>de.hilling.junit.cdi</groupId>
    <artifactId>cdi-test-core</artifactId>
    <version>6.0.0</version>
    <scope>test</scope>
</dependency>
```

The modules `cdi-test-jpa` (persistence) and `cdi-test-microprofile` (configuration) are optional.

## Pages

- [Tutorial](tutorial.md): four tests in about ten minutes. Start here.
- [Life cycle and scopes](scopes.md)
- [Mocks and test implementations](mocks.md)
- [Persistence](persistence.md) with `cdi-test-jpa`
- [Configuration](configuration.md) with `cdi-test-microprofile`
- [Extending cdi-test](extending.md): test events, own extensions, other mocking frameworks
- [Limits](limits.md)
- [Migration to 6.0.0](migration.md)

The code is on [GitHub](https://github.com/guhilling/cdi-test); the changes of each release are in the
[release notes](https://github.com/guhilling/cdi-test/blob/main/RELEASE-NOTES.md).
