# Persistence with cdi-test-jpa

Add `cdi-test-jpa`, a JPA provider and a JDBC driver in test scope, and the persistence units of the tests in
`src/test/resources/META-INF/persistence.xml`, as in step 4 of the [tutorial](tutorial.md). `cdi-test-jpa` brings
Narayana as manager for JTA (Jakarta Transactions) and a connection pool for JTA units.

## Injection

- `@PersistenceContext` injects an `EntityManager`, `@PersistenceUnit` an `EntityManagerFactory`, in beans and in
  test classes. Without `unitName`, the unit named `cdi-test` is used. An application server would take the only
  unit of the application instead; if your unit has another name, give `unitName`.
- `@PersistenceContext` gives only transaction-scoped, synchronized persistence contexts. An injection point with
  `type = EXTENDED`, `synchronization = UNSYNCHRONIZED` or `properties` fails each test that injects it with a
  `CdiTestException`; the other tests run. For such an `EntityManager`, inject the `EntityManagerFactory`, create it
  yourself and close it. Set properties for the unit in `persistence.xml`.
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

The injected `EntityManager` is a proxy that hands each call on:

- For a JTA unit, while the thread has a JTA transaction, to one `EntityManager` per transaction, as in an
  application server. It is closed when the transaction ends.
- Otherwise, and always for a resource-local unit, to one `EntityManager` per thread, kept until the test ends. An
  application server gives a JTA unit a new persistence context for each call instead. For a JTA unit, cdi-test
  clears this `EntityManager` after each JTA transaction on the thread in which the unit was used, so a `find` after
  a `@Transactional` call sees what the call committed.
- For a JTA unit without a transaction, `persist`, `merge`, `remove`, `refresh`, `flush`, `lock` and `find` with a
  lock throw a `TransactionRequiredException`, as in an application server. Run such code in a transaction (for
  example without `@Transactional(NEVER)` on the test), or use a resource-local unit.

cdi-test closes all of them when the test ends. `close()` on the injected one throws an `IllegalStateException`.

## Transactions

cdi-test begins a JTA transaction before each test and commits it after the test, also if the test failed. A
transaction marked rollback-only is rolled back instead. If the transaction was rolled back before the test ended
without the test asking for it, for example because it timed out, the test fails: its changes are lost. Committed rows
stay for the next test unless a [database cleaner](#database-cleaning) removes them.

`@Transactional` on a test decides whether it gets a transaction, as in Jakarta Transactions: `REQUIRED` (the
default), `REQUIRES_NEW` and `MANDATORY` give one, `SUPPORTS`, `NOT_SUPPORTED` and `NEVER` give none. The nearest
annotation counts: the test method, then the test class with its superclasses, then for a `@Nested` test the
enclosing classes, the innermost first. `rollbackOn` and `dontRollbackOn` are not read on a test.

<!-- snippet: integration-tests/docs-examples/src/test/java/de/hilling/junit/cdi/docs/persistence/TransactionalRulesTest.java#class -->
```java
@ExtendWith(CdiTestJunitExtension.class)
@Transactional(TxType.NEVER)
class TransactionalRulesTest {

    @Inject
    private UserTransaction userTransaction;

    @Test
    void theClassSaysNever() throws Exception {
        assertEquals(Status.STATUS_NO_TRANSACTION, userTransaction.getStatus());
    }

    @Test
    @Transactional
    void theMethodWins() throws Exception {
        assertEquals(Status.STATUS_ACTIVE, userTransaction.getStatus());
    }

    @Nested
    class Inner {

        @Test
        void theEnclosingClassCounts() throws Exception {
            assertEquals(Status.STATUS_NO_TRANSACTION, userTransaction.getStatus());
        }
    }
}
```

A test without a transaction can begin and end its own. A test that runs in the transaction of cdi-test cannot,
because nested transactions are not supported. This one injects the `EntityManager` through the producer above:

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

## Connections of JTA units

A JTA unit that names its database with a JDBC URL (`jakarta.persistence.jdbc.url`, `javax.persistence.jdbc.url` or
`hibernate.connection.url` in `persistence.xml`) gets its connections from a pool of cdi-test
([Agroal](https://agroal.github.io), at most 20 connections). They take part in the JTA transaction, so a rollback
also removes rows that were already flushed:

<!-- snippet: integration-tests/docs-examples/src/test/java/de/hilling/junit/cdi/docs/persistence/WithoutTransactionTest.java#rollback -->
```java
@Test
void rollbackRemovesFlushedRows() throws Exception {
    userTransaction.begin();
    entityManager.persist(new Member("Ada"));
    entityManager.flush();
    userTransaction.rollback();

    assertEquals(0, repository.count());
}
```

This works with every JDBC driver; no XA driver and no JNDI are needed. cdi-test reads URL, user, password and driver
from `persistence.xml`; the pool settings of the provider, such as `hibernate.connection.pool_size`, do not apply.
Outside of a transaction the connections are in auto-commit mode. A unit with a `jta-data-source`,
`jakarta.persistence.jtaDataSource`, `hibernate.connection.datasource` or `hibernate.connection.provider_class` keeps
its own connections; then they must take part in the JTA transaction themselves. A URL that is set only outside of
`persistence.xml`, for example in `hibernate.properties`, is not seen by cdi-test.

Their connections take part in the transaction with a one-phase commit, as "last resources". Several such units can
take part in one transaction. Narayana allows this only with its setting `allowMultipleLastResources`, and once it is
set, Narayana warns that a commit across several of them is unsafe: a failure between the commits leaves the
databases out of step. cdi-test sets it only if `persistence.xml` has more than one unit that gets a pool; then
Narayana warns once in a test run (ARJUNA012142, ARJUNA012139, and ARJUNA012141 for the first transaction that uses
several). With a single such unit there is no warning.

If your tests bring their own `jbossts-properties.xml`, copy these entries of the one in `cdi-test-jpa` into it:

<!-- snippet: cdi-test-jpa/src/main/resources/jbossts-properties.xml#jta-connections -->
```xml
<!-- names this transaction manager in the Xids of enlisted connections; without it Narayana warns on each one -->
<entry key="CoreEnvironmentBean.nodeIdentifier">cdi-test</entry>

<!--
  The connections of a JTA unit with a JDBC URL take part in the transaction as "last resources" (one-phase
  commit, after all two-phase resources; Agroal marks them with org.jboss.tm.LastResource).
-->
<entry key="JTAEnvironmentBean.lastResourceOptimisationInterfaceClassName">org.jboss.tm.LastResource</entry>
```

## Resource-local units

A unit with `transaction-type="RESOURCE_LOCAL"`, the default in Java SE, gets no transaction: use
`entityManager.getTransaction()`. For the transaction of the test, set `transaction-type="JTA"`, with Hibernate also
the property `hibernate.transaction.jta.platform=Narayana`. JTA units need Hibernate: cdi-test cannot connect
EclipseLink to the transaction manager, so a JTA unit with EclipseLink fails with a `CdiTestException` when the first
test uses it. Resource-local units work with Hibernate and EclipseLink.

## Database cleaning

Write one bean that implements `DatabaseCleaner` (package `de.hilling.junit.cdi.jpa`) in your test sources, as in the
[tutorial](tutorial.md). Before the transaction of each test begins, cdi-test calls it with a JDBC connection for each
unit that a `@PersistenceContext` or `@PersistenceUnit` injection point names anywhere in the application. The
connection has auto-commit off, and the cleaner must commit itself. If it throws, the test fails.

The cleaner deletes rows behind the back of the JPA provider, and the `EntityManagerFactory` of a unit lives for the
whole run. So after each clean of a unit, cdi-test empties its shared cache (`getCache().evictAll()`), and neither
EclipseLink's object cache, which is on by default, nor Hibernate's second-level cache returns deleted entities.

## EJBs

`@Stateless` beans become `@RequestScoped`, `@Stateful` and `@Singleton` beans `@ApplicationScoped`. Other EJB
services, such as `@TransactionAttribute`, are not provided. To inject with `@EJB`, see
[Extending cdi-test](extending.md).
