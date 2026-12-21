# Tutorial

In about ten minutes you write four tests for a small application: a registration that sends a welcome mail, and a
repository that stores members in a database. Every test on this page runs in the build of cdi-test; the code is in
[integration-tests/docs-examples](https://github.com/guhilling/cdi-test/tree/main/integration-tests/docs-examples).

## Set-up

Add these dependencies, here with the versions that cdi-test is built with:

<!-- unchecked -->
```xml
<dependency>
    <groupId>de.hilling.junit.cdi</groupId>
    <artifactId>cdi-test-core</artifactId>
    <version>6.0.0</version>
    <scope>test</scope>
</dependency>
<dependency>
    <groupId>org.junit.jupiter</groupId>
    <artifactId>junit-jupiter</artifactId>
    <version>6.1.3</version>
    <scope>test</scope>
</dependency>
<dependency>
    <groupId>org.mockito</groupId>
    <artifactId>mockito-junit-jupiter</artifactId>
    <version>5.25.0</version>
    <scope>test</scope>
</dependency>
```

`cdi-test-core` brings Weld and Mockito. It logs through SLF4J; add a binding such as `slf4j-simple` to see its
messages.

CDI finds beans only in archives (jars and class folders) that contain a file `META-INF/beans.xml`. Put this file
into `src/main/resources/META-INF` and into `src/test/resources/META-INF`:

<!-- snippet: integration-tests/docs-examples/src/main/resources/META-INF/beans.xml -->
```xml
<?xml version="1.0"?>
<beans xmlns="https://jakarta.ee/xml/ns/jakartaee"
       xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
       xsi:schemaLocation="https://jakarta.ee/xml/ns/jakartaee https://jakarta.ee/xml/ns/jakartaee/beans_4_0.xsd"
       bean-discovery-mode="all">
</beans>
```

The application has two beans. `Registration` uses `MailSender`, whose method `send(to, text)` needs a mail server:

<!-- snippet: integration-tests/docs-examples/src/main/java/de/hilling/junit/cdi/docs/tutorial/Registration.java#class -->
```java
@ApplicationScoped
public class Registration {

    @Inject
    private MailSender mailSender;

    public String welcomeText(String name) {
        return "Welcome, " + name + "!";
    }

    public void register(String name, String email) {
        mailSender.send(email, welcomeText(name));
    }
}
```

## Step 1: a first test

<!-- snippet: integration-tests/docs-examples/src/test/java/de/hilling/junit/cdi/docs/tutorial/RegistrationTest.java#class -->
```java
import static org.junit.jupiter.api.Assertions.assertEquals;

import de.hilling.junit.cdi.CdiTestJunitExtension;
import jakarta.inject.Inject;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

@ExtendWith(CdiTestJunitExtension.class)
class RegistrationTest {

    @Inject
    private Registration registration;

    @Test
    void welcomeText() {
        assertEquals("Welcome, Ada!", registration.welcomeText("Ada"));
    }
}
```

`CdiTestJunitExtension` starts the CDI container at the first test and keeps it for all later tests. Before each
test it injects the fields annotated with `@Inject`, here the real bean `Registration`.

## Step 2: replace a bean by a mock

`register` calls `MailSender`. This test replaces it by a Mockito mock; `@Mock` and `MockitoExtension` come from
`mockito-junit-jupiter`:

<!-- snippet: integration-tests/docs-examples/src/test/java/de/hilling/junit/cdi/docs/tutorial/RegistrationMockTest.java#class -->
```java
@ExtendWith(CdiTestJunitExtension.class)
@ExtendWith(MockitoExtension.class)
class RegistrationMockTest {

    @Mock
    private MailSender mailSender;

    @Inject
    private Registration registration;

    @Test
    void sendsWelcomeMail() {
        registration.register("Ada", "ada@example.com");

        verify(mailSender).send("ada@example.com", "Welcome, Ada!");
    }
}
```

The mock replaces the bean wherever it is injected, here inside `Registration`, and only in this test.

Mind the two `@ExtendWith` lines. `MockitoExtension` creates the `@Mock` fields; without it they stay `null`. It must
come after `CdiTestJunitExtension`, so that cdi-test sees the mocks. In the wrong order the test fails with a
`CdiTestException` that says so.

## Step 3: a test implementation

A test implementation is a bean in your test sources that can stand in for another one:

<!-- snippet: integration-tests/docs-examples/src/test/java/de/hilling/junit/cdi/docs/tutorial/RecordingMailSender.java#class -->
```java
@ActivatableTestImplementation
public class RecordingMailSender extends MailSender {

    private final List<String> recipients = new ArrayList<>();

    @Override
    public void send(String to, String text) {
        recipients.add(to);
    }

    public List<String> getRecipients() {
        return recipients;
    }
}
```

It replaces its superclass `MailSender`, but only in tests that inject it:

<!-- snippet: integration-tests/docs-examples/src/test/java/de/hilling/junit/cdi/docs/tutorial/RegistrationTestImplementationTest.java#class -->
```java
@ExtendWith(CdiTestJunitExtension.class)
class RegistrationTestImplementationTest {

    @Inject
    private RecordingMailSender mailSender;

    @Inject
    private Registration registration;

    @Test
    void sendsWelcomeMail() {
        registration.register("Ada", "ada@example.com");

        assertEquals(List.of("ada@example.com"), mailSender.getRecipients());
    }
}
```

## Step 4: a test with a database

Add `cdi-test-jpa`, a JPA provider and a database. H2 runs in memory, so no database server is needed.

<!-- unchecked -->
```xml
<dependency>
    <groupId>de.hilling.junit.cdi</groupId>
    <artifactId>cdi-test-jpa</artifactId>
    <version>6.0.0</version>
    <scope>test</scope>
</dependency>
<dependency>
    <groupId>org.hibernate.orm</groupId>
    <artifactId>hibernate-core</artifactId>
    <version>7.4.18.Final</version>
    <scope>test</scope>
</dependency>
<dependency>
    <groupId>com.h2database</groupId>
    <artifactId>h2</artifactId>
    <version>2.5.252</version>
    <scope>test</scope>
</dependency>
```

The repository stores `Member`, a plain JPA entity with an id and a name:

<!-- snippet: integration-tests/docs-examples/src/main/java/de/hilling/junit/cdi/docs/tutorial/MemberRepository.java#class -->
```java
@ApplicationScoped
public class MemberRepository {

    @PersistenceContext(unitName = "members")
    private EntityManager entityManager;

    public void add(Member member) {
        entityManager.persist(member);
    }

    public long count() {
        return entityManager.createQuery("select count(m) from Member m", Long.class)
                            .getSingleResult();
    }
}
```

The tests need a persistence unit of this name in `src/test/resources/META-INF/persistence.xml`:

<!-- snippet: integration-tests/docs-examples/src/test/resources/META-INF/persistence.xml#members -->
```xml
<persistence-unit name="members" transaction-type="JTA">
    <class>de.hilling.junit.cdi.docs.tutorial.Member</class>
    <properties>
        <property name="jakarta.persistence.jdbc.url" value="jdbc:h2:mem:members"/>
        <property name="jakarta.persistence.schema-generation.database.action" value="create"/>
        <property name="hibernate.transaction.jta.platform" value="Narayana"/>
    </properties>
</persistence-unit>
```

cdi-test runs each test in a transaction and commits it at the end, so the rows of one test are still there in the
next one. A `DatabaseCleaner` in your test sources removes them before each test:

<!-- snippet: integration-tests/docs-examples/src/test/java/de/hilling/junit/cdi/docs/tutorial/MemberTableCleaner.java#class -->
```java
public class MemberTableCleaner implements DatabaseCleaner {

    @Override
    public void run(Connection connection) throws SQLException {
        try (Statement statement = connection.createStatement()) {
            statement.executeUpdate("delete from Member");
        }
        connection.commit();
    }
}
```

Now each test starts with an empty table, and both tests pass in any order:

<!-- snippet: integration-tests/docs-examples/src/test/java/de/hilling/junit/cdi/docs/tutorial/MemberRepositoryTest.java#class -->
```java
@ExtendWith(CdiTestJunitExtension.class)
class MemberRepositoryTest {

    @Inject
    private MemberRepository repository;

    @Test
    void addAda() {
        repository.add(new Member("Ada"));

        assertEquals(1, repository.count());
    }

    @Test
    void addGrace() {
        repository.add(new Member("Grace"));

        assertEquals(1, repository.count());
    }
}
```

## Next

Read [Life cycle and scopes](scopes.md), [Mocks and test implementations](mocks.md) and
[Persistence](persistence.md) for the details.
