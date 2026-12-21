# Mocks and test implementations

A bean can be replaced in one test by a Mockito mock or a test implementation, and in all tests by a global test
implementation.

## Which beans can be replaced

cdi-test intercepts the calls of beans and passes them to the replacement, whoever calls: the test or another bean.
It matches calls by the class of the bean, so replace the bean's own class, not an interface or a superclass. A bean
can be intercepted if its class

- is a top-level class, not a nested one,
- is not final and has no public final methods,
- has a public constructor without parameters, also if the bean uses constructor injection,
- is not annotated with `@BypassTestInterceptor`,
- is not in a package that starts with `java`, `javax`, `jakarta`, `com.sun`, `org.jboss`, `org.wildfly` or
  `org.apache.deltaspike`.

Beans from producer methods and fields cannot be replaced (see [Limits](limits.md)).

## Mockito mocks

A Mockito mock created while a test runs replaces the bean of the mocked class until the test ends. Create it

- in a `@Mock` field or a `@Mock` parameter of the test method, with `MockitoExtension` registered after
  `CdiTestJunitExtension`, as in the [tutorial](tutorial.md), or
- with `Mockito.mock` in the test or in a `@BeforeEach` method; this needs no `MockitoExtension`:

<!-- snippet: integration-tests/docs-examples/src/test/java/de/hilling/junit/cdi/docs/mocks/MockInBeforeEachTest.java#method -->
```java
@BeforeEach
void createMock() {
    mailSender = mock(MailSender.class);
}
```

A mock of a type without a bean is an ordinary mock. Several mocks of one class are allowed, but a call of the bean
of that class then fails, because cdi-test cannot tell which mock is meant.

## Test implementations

A class annotated with `@ActivatableTestImplementation` is active in each test whose class has a field of its type,
usually injected. It replaces its superclass, or the classes named in the annotation. It need not extend them: a call
goes to the method with the same name and parameter types, or throws an `IllegalStateException`.

<!-- snippet: integration-tests/docs-examples/src/test/java/de/hilling/junit/cdi/docs/mocks/FailingMailSender.java#class -->
```java
@ActivatableTestImplementation(MailSender.class)
public class FailingMailSender {

    public void send(String to, String text) {
        throw new IllegalStateException("mail server is down");
    }
}
```

It is `@TestScoped`: each test gets a new instance, and the injected instance receives the calls.

## Global test implementations

`@GlobalTestImplementation` makes a class a CDI alternative (priority 100) for all tests. It needs the type of the
injection points it serves, for example by extending the bean class:

<!-- snippet: integration-tests/docs-examples/src/test/java/de/hilling/junit/cdi/docs/mocks/FixedToday.java#class -->
```java
@GlobalTestImplementation
public class FixedToday extends Today {

    @Override
    public LocalDate date() {
        return LocalDate.of(2026, 1, 1);
    }
}
```

A test cannot switch it off, but can mock `FixedToday`. The annotation also works on producer methods and fields.

## Set-up mistakes that are reported

cdi-test fails a test with a `CdiTestException` that says what to change if it finds one of these mistakes:

- a mock of an interface, of a superclass of the bean's class, or of a bean that cannot be intercepted;
- a mock created before the test started: in a field initializer, a constructor, a `@BeforeAll` method, or by
  `MockitoExtension` registered before `CdiTestJunitExtension`;
- a mock of a bean that the test also replaces by a test implementation;
- a test implementation that names no class, an interface, or a class that cannot be intercepted; two test
  implementations of one bean;
- `@PostConstruct`, `@PreDestroy` or `static` members with `@Inject` in a test class;
- a field with an annotation that cdi-test turns into `@Inject` (see [Extending cdi-test](extending.md)) in a test
  class that is not public or is `@Nested`, where it is not injected;
- two tests running at the same time (see [Limits](limits.md)).

Only mocks of types that the test injects, directly or through its beans, are checked.
