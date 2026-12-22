[![Build CDI Test](https://github.com/guhilling/cdi-test/actions/workflows/maven.yml/badge.svg)](https://github.com/guhilling/cdi-test/actions/workflows/maven.yml)
[![CodeQL](https://github.com/guhilling/cdi-test/actions/workflows/codeql-analysis.yml/badge.svg)](https://github.com/guhilling/cdi-test/actions/workflows/codeql-analysis.yml)
[![Coverage (Sonar)](https://sonarcloud.io/api/project_badges/measure?project=de.hilling.junit.cdi%3Acdi-test&metric=coverage)](https://sonarcloud.io/dashboard?id=de.hilling.junit.cdi%3Acdi-test)
[![Status (Sonar)](https://sonarcloud.io/api/project_badges/measure?project=de.hilling.junit.cdi%3Acdi-test&metric=alert_status)](https://sonarcloud.io/dashboard?id=de.hilling.junit.cdi%3Acdi-test)
[![Maintainability (Sonar)](https://sonarcloud.io/api/project_badges/measure?project=de.hilling.junit.cdi%3Acdi-test&metric=sqale_rating)](https://sonarcloud.io/dashboard?id=de.hilling.junit.cdi%3Acdi-test)
[![Maven Central](https://img.shields.io/maven-central/v/de.hilling.junit.cdi/cdi-test.svg)](http://search.maven.org/#search|gav|1|g:"de.hilling.junit.cdi"%20AND%20a:"cdi-test")

# cdi-test: A JUnit extension for easy and efficient testing of CDI components

cdi-test is available under the [The Apache Software License, Version 2.0](http://www.apache.org/licenses/LICENSE-2.0.txt)

## Why should you use it?

If you're developing  [Jakarta EE (Java EE)](https://jakarta.ee) or just plain [CDI](http://weld.cdi-spec.org)
applications or libraries you'll probably want to unit test your code. If you don't you _really_ should.
With cdi-test there's no excuse not to do it ;-)

As CDI doesn't come with any "standard" unit test capabilities you need some way to test your components in your
[JUnit 5](https://junit.org/junit5/) tests. This is not easily accomplished especially when compared with the junit
integration of [Spring Boot](https://spring.io/projects/spring-boot).

## Highlights

cdi-test is targeted at running unit, component and integration tests at scale. It accomplishes this with:
- Only booting the cdi container once for all unit tests. This allows for running a huge number of tests even 
  in big projects where booting might take some time.
- cdi-test uses [Weld (the cdi reference implementation)](http://weld.cdi-spec.org) as cdi container. So you can 
  use the exact same cdi container as in your application runtime in case you're running e.g.
  [Wildfly](https://www.wildfly.org),
  [JBoss EAP](https://www.redhat.com/en/technologies/jboss-middleware/application-platform),
  [GlassFish](https://javaee.github.io/glassfish/) or
  [Oracle WebLogic](https://www.oracle.com/middleware/technologies/weblogic.html).
- cdi-test supports mocks and test alternatives for CDI beans. These can be activated per test class. So you can 
  freely choose what you want to test and need to mock test-by-test.
- Well tested and maintained and used in real projects with thousands of unit tests.


## Compatibility

- CDI 4.1 with [Weld](http://weld.cdi-spec.org) 6
- Java 17+ (tested with the long-term versions 17, 21 and 25)
- [Jakarta EE 11](https://jakarta.ee/release/11/)
  - Includes using EJBs with some restrictions (module ``cdi-test-jpa``). Injection and creation of ``@Stateful``,
    ``@Stateless`` and ``@Singleton`` ejbs.
  - Supports JPA with JTA (Narayana) and resource-local units, also several units in one test (module
    ``cdi-test-jpa``). JTA units need Hibernate; resource-local units work with Hibernate or EclipseLink. Inject the
    EntityManager via ``@PersistenceContext``, or via ``@Inject`` with a producer field (see
    [Migration from cdi-test-jee](#migration-from-cdi-test-jee)).
  - Tested with Hibernate 7 and EclipseLink 5 (Jakarta Persistence 3.2).
  - Projects on Jakarta EE 9 or 10 stay on cdi-test 5.0.x or 4.x, projects still using the ``javax`` namespace
    on 3.x.
- [JUnit](https://junit.org) Jupiter
- [Microprofile Config](https://github.com/eclipse/microprofile-config) 3.x
  - Supports injecting test specific properties using annotations, see
    [Configuration values in tests](#configuration-values-in-tests).
- [Mockito](https://site.mockito.org) is supported and used internally.

## Short example, please!
Most basic:

https://github.com/guhilling/cdi-test/blob/36a3302fa4cae9e66aa0c6fea369a2e92efba70c/cdi-test-core/src/test/java/de/hilling/junit/cdi/SimpleTest.java#L11-L22

Using mocks:

https://github.com/guhilling/cdi-test/blob/36a3302fa4cae9e66aa0c6fea369a2e92efba70c/cdi-test-core/src/test/java/de/hilling/junit/cdi/MockProxyTest.java#L16-L30

A Mockito mock in a field of the test replaces the bean behind the type of the field: the bean of that class, or the
one bean that ``@Inject`` of that interface or superclass gets. A mock created in the test method replaces only a bean
of exactly its class. If a mock in a field cannot replace a bean (several beans fit, the bean comes from a producer,
or its class cannot be intercepted), the test fails with a ``CdiTestException`` that says why. Details are in the
[documentation](https://cdi-test.hilling.de).

## Configuration values in tests

With ``cdi-test-microprofile`` in test scope, ``@ConfigPropertyValue`` sets MicroProfile Config values for tests:

```java
@ExtendWith(CdiTestJunitExtension.class)
@ConfigPropertyValue(name = "mail.sender", value = "test@example.com")
class MailTest {

    @Test
    @ConfigPropertyValue(name = "mail.retries", value = "0")
    void noRetries() {
        // mail.sender is test@example.com, mail.retries is 0
    }
}
```

- The values are a source of the application's own configuration (SmallRye Config) with ordinal 10000. They win over
  ``microprofile-config.properties``, system properties and environment variables, and everything sees them:
  ``@ConfigProperty`` of any type, ``@Inject Config``, ``ConfigProvider.getConfig()`` and expressions like
  ``${name}``.
- A value holds for one test. It is set before the test instances are injected and removed after the test.
- Values come from the superclasses of the test class first, then from the test class; for a ``@Nested`` test from
  the enclosing classes first, outermost first; the test method comes last. A later value for the same name wins.
- A required property (no ``defaultValue``, not ``Optional``) needs a value when the container starts, because
  SmallRye checks every injection point before any test runs. Put a value into
  ``src/test/resources/META-INF/microprofile-config.properties``.
- A value read once stays as long as the object that read it. Application scoped beans are created again for every
  test, so they see the values of the current test. Beans that live longer (``@Singleton``, ``@TestSuiteScoped``)
  keep what they read when they were created; let them read the value when they need it. ``@ConfigMapping`` and
  ``@ConfigProperties`` objects keep the values of the container start.

## Moved classes in 6.0.0

No package is in more than one jar any more, so the jars also work on the module path. Their module names are
``de.hilling.junit.cdi.api``, ``de.hilling.junit.cdi.core``, ``de.hilling.junit.cdi.jpa`` and
``de.hilling.junit.cdi.microprofile``.

- ``InvocationTargetManager`` moved from ``de.hilling.junit.cdi.scope`` to ``de.hilling.junit.cdi``. Change the import.
- ``DatabaseCleaner`` moved from ``de.hilling.junit.cdi.jee.jpa`` to ``de.hilling.junit.cdi.jpa``. Change the import.
- Classes that only cdi-test itself uses are now in packages named ``internal``. Do not use them; they can change in
  any release.

All changes of 6.0.0 are listed in the [release notes](RELEASE-NOTES.md).

## Migration from cdi-test-jee

The module ``cdi-test-jee`` is removed in 6.0.0. Use ``cdi-test-jpa`` instead, together with your JPA provider in
test scope as before:

```xml
<dependency>
    <groupId>de.hilling.junit.cdi</groupId>
    <artifactId>cdi-test-jpa</artifactId>
    <version>${cdi-test.version}</version>
    <scope>test</scope>
</dependency>
```

What is different:

- **JTA is there.** ``cdi-test-jpa`` brings Narayana. Without ``@Transactional`` on the test, every test runs in a
  JTA transaction that is committed when the test ends, also if the test failed (rolled back if it is marked
  rollback-only). If the transaction was rolled back before, for example because it timed out, the test fails.
  ``UserTransaction`` and ``@Transactional`` on your beans work.
- **``@Transactional`` on a test** decides whether cdi-test begins a transaction for it, as in Jakarta
  Transactions:
  - ``REQUIRED`` (the default value), ``REQUIRES_NEW`` and ``MANDATORY`` run the test in a transaction;
    ``SUPPORTS``, ``NOT_SUPPORTED`` and ``NEVER`` run it without one.
  - The annotation on the test method overrides the one on the test class. The annotation of a superclass of the test
    class counts too. For a ``@Nested`` test the enclosing classes count after the nested class, the nearest first.
  - ``rollbackOn`` and ``dontRollbackOn`` are not read on a test.
- **No ``EntityManagerResourcesProvider``.** Inject with ``@PersistenceContext(unitName = "...")`` and
  ``@PersistenceUnit(unitName = "...")``. If your code injects the EntityManager with ``@Inject``, replace your
  producer method by a producer field (add a qualifier for a second unit):
  ```java
  @ApplicationScoped
  public class EntityManagerProducer {
      @Produces
      @PersistenceContext(unitName = "my-unit")
      private EntityManager entityManager;
  }
  ```
  ``@PersistenceContext`` is no longer turned into ``@Inject``, so producers that served ``@PersistenceContext``
  fields are not used any more.
- **Resource-local units get no transaction.** ``cdi-test-jee`` began a resource-local transaction for every test and
  committed it at the end. ``cdi-test-jpa`` does not: a unit with ``transaction-type="RESOURCE_LOCAL"`` gets one
  EntityManager per thread, and you begin and commit with ``entityManager.getTransaction()`` in the test or in your
  code. In Java SE a unit without ``transaction-type`` is resource-local. To use the JTA transaction of the test
  instead, set ``transaction-type="JTA"`` (with Hibernate also ``hibernate.transaction.jta.platform=Narayana``).
- **JTA units and their connections.** A JTA unit that names its database with ``jakarta.persistence.jdbc.url`` (or
  ``hibernate.connection.url``) gets its connections from a pool of cdi-test ([Agroal](https://agroal.github.io))
  that enlists them in the JTA transaction, so a rollback also removes rows that were already flushed. This works
  with every JDBC driver, no XA driver and no JNDI needed. cdi-test reads the URL, ``user``, ``password`` and
  ``driver`` from ``persistence.xml``; Hibernate's own pool settings are not used for such a unit. A unit with a
  ``jta-data-source``, ``hibernate.connection.datasource`` or ``hibernate.connection.provider_class`` keeps it: then
  its connections must take part in the JTA transaction themselves. JTA units with EclipseLink are refused with a
  message, because cdi-test cannot connect EclipseLink to the transaction manager.
- **``DatabaseCleaner``** keeps its name but is now in the package ``de.hilling.junit.cdi.jpa``. It runs when each test starts,
  for every unit used by a ``@PersistenceContext`` or ``@PersistenceUnit`` injection point, and gets the connection
  through ``EntityManager.runWithConnection`` (Jakarta Persistence 3.2, so Hibernate 7 or EclipseLink 5). The
  ``ConnectionWrapper`` classes are gone. The cleaner gets the connection with auto-commit off and must commit
  itself. A cleaner that throws fails the test.

# In-depth Documentation
See the [Documentation on github pages](https://cdi-test.hilling.de).

# Contributing
[Contribution guidelines for this project](CONTRIBUTING.md)

# LICENSE
 Copyright 2015 Gunnar Hilling

   Licensed under the Apache License, Version 2.0 (the "License");
   you may not use this file except in compliance with the License.
   You may obtain a copy of the License at

   http://www.apache.org/licenses/LICENSE-2.0

   Unless required by applicable law or agreed to in writing, software
   distributed under the License is distributed on an "AS IS" BASIS,
   WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
   See the License for the specific language governing permissions and
   limitations under the License.

# Sponsors

JProfiler supports open source projects with its full-featured Java Profiler. Click the JProfiler logo below to learn more.

<a href="https://www.ej-technologies.com/products/jprofiler/overview.html" target="_blank" title="JProfiler">
  <img src="https://www.ej-technologies.com/images/product_banners/jprofiler_large.png" alt="JProfiler">
</a>
<a href="https://www.jetbrains.com/?from=cdi-test" target="_blank" title="JetBrains">
  <img src=".logos/jetbrains-variant-2.svg" alt="JetBrains Logo">
</a>
