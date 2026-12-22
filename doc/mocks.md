# Mocks and test implementations

A bean can be replaced in one test by a Mockito mock or a test implementation, and in all tests by a global test
implementation.

## Which beans can be replaced

cdi-test intercepts the calls of beans and passes them to the replacement, whoever calls: the test or another bean.
It matches calls by the class of the bean. A bean can be intercepted if its class

- is not final, and has no final methods other than private or static ones,
- has a constructor without parameters or one annotated with `@Inject`, and that constructor is not private,
- is not an enum, an anonymous or a local class (a nested class is fine),
- is not annotated with `@BypassTestInterceptor`,
- is not in a package that starts with `java`, `javax`, `jakarta`, `com.sun`, `org.jboss`, `org.wildfly` or
  `org.apache.deltaspike`.

Beans from producer methods and fields cannot be replaced (see [Limits](limits.md)).

## Mockito mocks

A mock in a field of the test replaces a bean: a `@Mock` or `@Spy` field, or a field set to `Mockito.mock(…)`, also in
the enclosing class of a `@Nested` test. Which bean:

- the bean of the field's type, if that type is the class of a bean;
- otherwise the bean that `@Inject` of the field's type gets, with the qualifiers of the field. So a mock of an
  interface or a superclass replaces the one bean behind it.

<!-- snippet: integration-tests/docs-examples/src/test/java/de/hilling/junit/cdi/docs/mocks/InterfaceMockTest.java#class -->
```java
@ExtendWith(CdiTestJunitExtension.class)
@ExtendWith(MockitoExtension.class)
class InterfaceMockTest {

    @Mock
    private ExchangeRates rates;

    @Inject
    private PriceCalculator calculator;

    @Test
    void mockReplacesTheBeanBehindTheInterface() {
        when(rates.rate("USD")).thenReturn(0.5);

        assertEquals(5.0, calculator.inEuro(10.0, "USD"));
    }
}
```

`@Mock` fields need `MockitoExtension`. cdi-test reads the fields right before the test method, after the
`@BeforeEach` methods. Fields of a type with no bean are plain mocks. Static fields, injected fields and fields of a
type in `java` or `javax` are not read.

A mock created while the test runs, in the test method, in a `@BeforeEach` method or as a `@Mock` parameter, replaces
only a bean of exactly its class, and from the moment it is created:

<!-- snippet: integration-tests/docs-examples/src/test/java/de/hilling/junit/cdi/docs/mocks/MockInBeforeEachTest.java#method -->
```java
@BeforeEach
void createMock() {
    mailSender = mock(MailSender.class);
}
```

So mocks of a bean's own class also work in the `@BeforeEach` methods, if `MockitoExtension` is registered after
`CdiTestJunitExtension`; in the other order, `@Mock` fields replace beans only from the test method on. A mock of an
interface created in the test method is an ordinary mock and replaces nothing.

Several mocks of one class are allowed, but a call of the bean of that class then fails, because cdi-test cannot tell
which mock is meant.

## Test implementations

A class annotated with `@ActivatableTestImplementation` is active in each test whose class has a field of its type,
usually injected; in a `@Nested` test also if an enclosing class has one. It replaces its superclass, or the classes
named in the annotation. It need not extend them: a call goes to the method with the same name and parameter types,
or throws an `IllegalStateException`.

<!-- snippet: integration-tests/docs-examples/src/test/java/de/hilling/junit/cdi/docs/mocks/FailingMailSender.java#class -->
```java
@ActivatableTestImplementation(MailSender.class)
public class FailingMailSender {

    public void send(String to, String text) {
        throw new IllegalStateException("mail server is down");
    }
}
```

It is `@TestScoped`: each test gets a new instance, and the injected instance receives the calls. If an enclosing
class and a `@Nested` class have different test implementations of one bean, the one of the nested class is used.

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

- a mock in a field, or one given to [`addMock`](extending.md#another-mocking-framework), that cannot replace a bean:
  several beans have its type, the bean comes from a producer, its class cannot be intercepted, or the test also
  activates a test implementation for it; for `addMock` also a type that no bean has;
- a test implementation that names no class, an interface, or a class that cannot be intercepted; two test
  implementations of one bean;
- `@PostConstruct`, `@PreDestroy` or `static` members with `@Inject` in a test class;
- a field with an annotation that cdi-test turns into `@Inject` (see [Extending cdi-test](extending.md)) in a test
  class that is not public or is `@Nested`, where it is not injected;
- two tests running at the same time (see [Limits](limits.md));
- with `cdi-test-jpa`, a `@PersistenceContext` with `type = EXTENDED`, `synchronization = UNSYNCHRONIZED` or
  `properties`, in each test that injects it (see [Persistence](persistence.md#injection)).

Only mocks in fields and mocks given to `addMock` are checked. A mock that is only a value, for example for an object
the test creates itself, is never reported if the test creates it in the test method. If such a mock in a field is
reported, move it into the test method.
