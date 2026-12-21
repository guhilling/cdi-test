# Persistence with cdi-test-jpa

Add `cdi-test-jpa`, a JPA provider and a JDBC driver in test scope, and the persistence units of the tests in
`src/test/resources/META-INF/persistence.xml`, as in step 4 of the [tutorial](tutorial.md). `cdi-test-jpa` brings
Narayana as manager for JTA (Jakarta Transactions).

## Injection

- `@PersistenceContext` injects an `EntityManager`, `@PersistenceUnit` an `EntityManagerFactory`, in beans and in
  test classes. Without `unitName`, the unit named `cdi-test` is used.
- `@Inject` works for an `EntityManager` with a producer field (add a qualifier for each further unit):

<!-- snippet: integration-tests/docs-examples/src/main/java/de/hilling/junit/cdi/docs/persistence/EntityManagerProducer.java#class -->
```java
@ApplicationScoped
public class EntityManagerProducer {

    @Produces
    @PersistenceContext(unitName = "members")
    private EntityManager entityManager;
}
```

- `@Inject UserTransaction` gives the JTA `UserTransaction`, and `@Transactional` on beans works.
- Each unit has one `EntityManagerFactory` for the whole test run, so its schema is created once.

The injected `EntityManager` behaves as in an application server. Behind it is one `EntityManager` per JTA transaction
(for a JTA unit) or else one per thread; cdi-test closes them when the transaction or the test ends. `close()` on the
injected one throws an `IllegalStateException`.

## Transactions

cdi-test begins a JTA transaction before each test and commits it after the test, also if the test failed. A
transaction marked rollback-only is rolled back instead. So rows stay for the next test unless a database cleaner
removes them.

With `@Transactional(TxType.NEVER)` on its class or method, a test gets no transaction. This one injects the
`EntityManager` through the producer above:

<!-- snippet: integration-tests/docs-examples/src/test/java/de/hilling/junit/cdi/docs/persistence/WithoutTransactionTest.java#method -->
```java
@Test
void commitYourself() throws Exception {
    assertEquals(Status.STATUS_NO_TRANSACTION, userTransaction.getStatus());

    userTransaction.begin();
    entityManager.persist(new Member("Ada"));
    userTransaction.commit();

    assertEquals(1, repository.count());
}
```

Only a test without `@Transactional` or with `@Transactional(TxType.REQUIRES_NEW)` gets a transaction; any other
value, also the default `REQUIRED`, means none. Put the annotation on the class or on the method, not on both.

## Resource-local units

A unit with `transaction-type="RESOURCE_LOCAL"`, the default in Java SE, gets no transaction: use
`entityManager.getTransaction()`. For the transaction of the test, set `transaction-type="JTA"`, with Hibernate also
the property `hibernate.transaction.jta.platform=Narayana`. JTA units with EclipseLink are not supported.

## Database cleaning

Write one bean that implements `DatabaseCleaner` (package `de.hilling.junit.cdi.jpa`) in your test sources, as in the
[tutorial](tutorial.md). Before the transaction of each test begins, cdi-test calls it with a JDBC connection for each
unit that a `@PersistenceContext` or `@PersistenceUnit` injection point names anywhere in the application. It must
commit itself. If it throws, the test fails.

## EJBs

`@Stateless` beans become `@RequestScoped`, `@Stateful` and `@Singleton` beans `@ApplicationScoped`. Other EJB
services, such as `@TransactionAttribute`, are not provided. To inject with `@EJB`, see
[Extending cdi-test](extending.md).
