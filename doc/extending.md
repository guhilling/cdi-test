# Extending cdi-test

## Test events

cdi-test fires a CDI event at four points of each test (see [Life cycle and scopes](scopes.md)). The event object is
JUnit's `ExtensionContext`; the qualifier `@TestEvent` names the point with a `TestState`: `STARTING` (before the
scopes of the test start), `STARTED` (before the test runs), `FINISHING` (after the test, the scopes are still active)
and `FINISHED` (after the scopes have ended). Every observer of `FINISHING` and `FINISHED` is called, also when an
observer before it throws; the test then fails with the first exception.

<!-- snippet: integration-tests/docs-examples/src/test/java/de/hilling/junit/cdi/docs/extending/StartedTests.java#class -->
```java
@TestSuiteScoped
@BypassTestInterceptor
public class StartedTests {

    private final List<String> names = new ArrayList<>();

    void started(@Observes @TestEvent(TestState.STARTED) ExtensionContext context) {
        names.add(context.getDisplayName());
    }

    public List<String> getNames() {
        return names;
    }
}
```

`@BypassTestInterceptor` tells cdi-test never to intercept the bean, so no test can replace it by accident.

## Beans in a JUnit extension

Register your own JUnit extension after `CdiTestJunitExtension`, and get beans with
`ContextControlWrapper.getInstance().getContextualReference(SomeBean.class)`.

## Annotations that become other annotations

cdi-test reads every file `cdi-test-annotations.properties` on the class path, as a properties file. Each entry names
an annotation and, after `=` or `:`, one that cdi-test adds wherever the first is found. The first annotation stays.
The added one has the default values of its members. Empty lines and comments (`#` or `!`) are fine. This file lets
`@EJB` inject like `@Inject`:

<!-- snippet: integration-tests/docs-examples/src/test/resources/cdi-test-annotations.properties -->
```properties
# @EJB fields are injected like @Inject fields
jakarta.ejb.EJB = jakarta.inject.Inject
```

Only classes that are not final, have no public final methods and have a public constructor without parameters are
changed. In a test class that is not public or is `@Nested`, use `@Inject`.

## Another mocking framework

cdi-test finds Mockito mocks by itself. Mocks of other frameworks, and fakes written by hand, are registered with
`InvocationTargetManager` (package `de.hilling.junit.cdi`): after `addMock(type, mock)`, calls of the bean go to
`mock`, until `removeMock(type, mock)` or the end of the test. `type` is the class of the bean, or an interface or a
superclass of it; then the bean that `@Inject` of `type` gets is replaced, as for a [mock in a field](mocks.md#mockito-mocks).
Call `addMock` while the test runs, for example in a `@BeforeEach` method. It throws a `CdiTestException` if no test
runs or the mock cannot replace a bean: no bean or several beans have the type, the bean comes from a producer, it
cannot be intercepted, or the test activates a test implementation for it. It throws an `IllegalArgumentException` if
`mock` is no instance of `type`.

<!-- snippet: integration-tests/docs-examples/src/test/java/de/hilling/junit/cdi/docs/extending/FakeMailSenderTest.java#class -->
```java
@ExtendWith(CdiTestJunitExtension.class)
class FakeMailSenderTest {

    @Inject
    private InvocationTargetManager invocationTargetManager;

    @Inject
    private Registration registration;

    private final FakeMailSender fake = new FakeMailSender();

    @BeforeEach
    void registerFake() {
        invocationTargetManager.addMock(MailSender.class, fake);
    }

    @Test
    void sendsWelcomeMail() {
        registration.register("Ada", "ada@example.com");

        assertEquals(List.of("ada@example.com"), fake.recipients);
    }

    @Vetoed
    static class FakeMailSender extends MailSender {

        private final List<String> recipients = new ArrayList<>();

        @Override
        public void send(String to, String text) {
            recipients.add(to);
        }
    }
}
```

`@Vetoed` keeps the fake from becoming a second bean of type `MailSender`.

The same with MockK in Kotlin, as a sketch: cdi-test is tested only with Mockito and with fakes written by hand.

<!-- unchecked -->
```kotlin
@ExtendWith(CdiTestJunitExtension::class)
@ExtendWith(MockKExtension::class)
class RegistrationTest {

    @MockK(relaxed = true)
    lateinit var mailSender: MailSender

    @Inject
    lateinit var invocationTargetManager: InvocationTargetManager

    @Inject
    lateinit var registration: Registration

    @BeforeEach
    fun registerMock() {
        invocationTargetManager.addMock(MailSender::class.java, mailSender)
    }

    @Test
    fun sendsWelcomeMail() {
        registration.register("Ada", "ada@example.com")

        verify { mailSender.send("ada@example.com", "Welcome, Ada!") }
    }
}
```
