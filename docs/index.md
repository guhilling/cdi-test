# cdi-test

[![Build CDI Test](https://github.com/guhilling/cdi-test/actions/workflows/maven.yml/badge.svg)](https://github.com/guhilling/cdi-test/actions/workflows/maven.yml)
[![CodeQL](https://github.com/guhilling/cdi-test/actions/workflows/codeql-analysis.yml/badge.svg)](https://github.com/guhilling/cdi-test/actions/workflows/codeql-analysis.yml)
[![Coverage (Sonar)](https://sonarcloud.io/api/project_badges/measure?project=de.hilling.junit.cdi%3Acdi-test&metric=coverage)](https://sonarcloud.io/dashboard?id=de.hilling.junit.cdi%3Acdi-test)
[![Status (Sonar)](https://sonarcloud.io/api/project_badges/measure?project=de.hilling.junit.cdi%3Acdi-test&metric=alert_status)](https://sonarcloud.io/dashboard?id=de.hilling.junit.cdi%3Acdi-test)
[![Maintainability (Sonar)](https://sonarcloud.io/api/project_badges/measure?project=de.hilling.junit.cdi%3Acdi-test&metric=sqale_rating)](https://sonarcloud.io/dashboard?id=de.hilling.junit.cdi%3Acdi-test)
[![Maven Central](https://img.shields.io/maven-central/v/de.hilling.junit.cdi/cdi-test.svg)](http://search.maven.org/#search|gav|1|g:"de.hilling.junit.cdi"%20AND%20a:"cdi-test")

## Main features:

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

## Tutorial

A quick tutorial is [also available](tutorial_5_minutes.md). Or just read on.

## Introduction

When testing projects that are based on cdi there are different approaches available. I'll discuss this topic
briefly to give you an idea what this library is all about.

### Run the tests in a production container

Nowadays as we package everything as a docker container it's possible to setup integration testing solutions using docker and
[Testcontainers](https://www.testcontainers.org) without too much fuss.

However this approach is not well suited for unit and component tests.

### Run the tests in a production-like container

This approach is taken by the [Arquillian](http://arquillian.org) framework. The advantages are:
* The application can be tested in the container.
* REST-endpoints can be tested via https. The same is possible for any remoting calls.
* Furthermore arquillian can be used to run tests from _inside the test container_, which makes it quite unique afaik.

However this approach also hase some disadvantages:
* Every test run requires an archive to be built and deployed which makes the testing slower. Too slow if you
  need to run thousends of test cases.
* Creating the deployments, especially resolving the required artifacts and classes, is not trivial.
* Setup tends to be complicated.

### Run unit and module tests in a test container

This is what this library does and it is all about running light-weight tests with easy to define boundaries.
I want my unit and module tests to start quick (startup/creation time) and to run fast even if there are
hundreds or thousands of tests in my project.
Indeed this is what this library was developed for in the first place.

Why is there no testing support readily available with cdi as there is with spring? Well, hm ... Actually because
spring is a product (one implementation) and this product has junit test support. cdi is just a standard in the first
place and as it is an api it doesn't define any testing hooks. Maybe it should require them.

[Apache DeltaSpike](https://deltaspike.apache.org) has a similar test runner as cdi-test but it's -
at least imho - not quite the same and not as easy to use and extend as cdi-test.

### Conclusion

cdi-test shouldn't do everything and it's not the right tool if you want to create integration tests. In this case take
a look at [Testcontainers](https://www.testcontainers.org) or maybe [Arquillian](http://arquillian.org).

If you want to test the components of your cdi application read on! I'll refer to the tests contained in the
cdi-test-core project. Maybe it's best to clone [cdi-test](https://github.com/guhilling/cdi-test.git) to play around
with the tests.

## Project setup

Additional to the junit 5 library you need the following dependencies:

* Obviously cdi-test:
```xml
    <dependency>
        <groupId>de.hilling.junit.cdi</groupId>
        <artifactId>cdi-test-core</artifactId>
        <version>3.4.0</version>
        <scope>test</scope>
    </dependency>
```
* You need an actual cdi implementation for your tests. cdi-test must use [Weld](http://weld.cdi-spec.org) and
  has a predefined version of [weld-se](https://search.maven.org/artifact/org.jboss.weld.se/weld-se-core) defined as a dependency. However you can override it with a different _minor_ or
  _bugfix_ version.
* [Apache DeltaSpike](https://deltaspike.apache.org) is no longer needed starting with cdi-test 3.3.x.
* Remember that many libraries you are using in a jee or microprofile application are provided by the runtime
environment, so you might have to pull them into the test scope manually. One example would be an implementation of JPA.
* cdi-test logs through [SLF4J](https://www.slf4j.org) and brings only its API. Add the binding for the logging
  framework you use to the test scope, for example `slf4j-jdk14`, `logback-classic` or `log4j-slf4j2-impl`.
  Without a binding SLF4J prints one warning and cdi-test logs nothing. cdi-test does not configure any logging
  framework itself.
* As a starting point you should probably check the pom.xml from the [integration-tests module](../integration-tests):

https://github.com/guhilling/cdi-test/blob/82e6e4c8df5a952798c9f4e91558baec473ecbc9/integration-tests/pom.xml#L24-L45


## Some internals and first test.

First the (not so) obvious: Don't forget to include a ``beans.xml`` for your tests or cdi won't find any of your testing 
components. The test instance itself is created by junit, not by cdi. This is different from the version
1.x and 2.x of cdi-test where the test case was created using cdi.

The junit engine is extended with ``CdiTestJunitExtension``.
Before each test, cdi-test lets weld inject into the instance junit created. Fields and methods annotated with
``@Inject`` are supported, with producer methods and qualifiers, and so are ``@Nested`` test classes.
Constructor injection is not possible, because junit calls the constructor. ``@PostConstruct`` and ``@PreDestroy``
methods of a test class are not called; use ``@BeforeEach`` and ``@AfterEach``.
Dependent scoped beans injected into the test are destroyed after the test.

In the example below we let the extension resolve and inject the ``SampleService`` which is under test, into the test.

```java
@ExtendWith(CdiTestJunitExtension.class)
public class SampleServiceTest {

    @Inject
    private SampleService sampleService;

    @Test
    public void createPerson() {
        Person person = new Person();
        sampleService.storePerson(person);
    }
}
```

The Service is resolved by the cdi implementation as usual. In the above test no cdi-test magic is done.

Well ... there is one thing: All standard scopes are created and destroyed just before any single test that is run.
This way it is possible to run the tests with decent performance and have them isolated from each other anyway.

The only beans that survive the test are the special ``@TestSuiteScoped`` beans. These are used in
cdi-test internally but you are certainly free to use them in your test support classes. This often makes sense for components
that should be replaced globally an might be expensive to create.

## Mocking beans

Taking a lot at the first example we might be tempted to look at ``SampleService`` closer:

```java
public class SampleService {

    @Inject
    private BackendService backendService;

    public void storePerson(Person person) {
        backendService.storePerson(person);
    }
}
```

Maybe we need to mock the ``BackendService`` for our unit test. This is easily done by just creating the required
mock object in the test class. It is necessary to add the ``MockitoExtension`` _after_ the ``CdiTestJunitExtension`` because
we add a listener for mock creation first:

```java
@ExtendWith(CdiTestJunitExtension.class)
@ExtendWith(MockitoExtension.class)
public class MockProxyTest {

    @Mock
    private BackendService backendService;

    @Inject
    private SampleService sampleService;

    @Test
    public void createPerson() {
        Person person = new Person();
        sampleService.storePerson(person);
        verify(backendService).storePerson(person);
    }

    @Test
    public void doNothing() {
        verifyZeroInteractions(backendService);
    }
}
```

By just defining the ``BackendService`` as a mock using the standard mockito annotation ``@Mock`` it is automatically 
used when calling the bean of type ``BackendService``.

Which bean a mock replaces:

* A mock in a field of the test (``@Mock``, ``@Spy``, or a field set to ``mock(...)``) replaces the bean behind the
  type of the field. If the type is the class of a bean, that bean is replaced. If it is an interface or a superclass,
  the bean that ``@Inject`` of this type gets is replaced; CDI qualifiers on the field are used for this, for example
  ``@Mock @Fast PaymentGateway``. The field is read right before the test method runs, after the ``@BeforeEach``
  methods, so it does not matter in which order the ``MockitoExtension`` is registered or whether the mock was created
  in a field initializer.
* A mock created in the test method, in a ``@BeforeEach`` method or as a ``@Mock`` parameter replaces only a bean of
  exactly its class. A mock of an interface created there is a plain value and replaces nothing.
* A mock of a type that no bean has is a plain collaborator. So is a mock in a static field, and a mock in a field of
  a type from ``java`` or ``javax``, for example ``Runnable`` or ``Supplier``.

Because we are reusing the ``MockitoExtension`` here we can also use all its features like mocking per test case as
described [in the Mockito documentation](https://static.javadoc.io/org.mockito/mockito-junit-jupiter/2.24.0/org/mockito/junit/jupiter/MockitoExtension.html) 

### How is this done?

Actually quite simple: During testing every bean call is executed with an additional interceptor that dispatches the calls. This 
is configured by the ``CdiTestJunitExtension`` that analyzes the test class for mock definitions.

So there is one fixed "method routing" defined per test class. In another module test you are free to use the actual
``BackendService`` together with ``SampleService``.

## Using another mocking framework

cdi-test finds Mockito mocks by itself, because Mockito reports every new mock to a listener. Other mocking
frameworks, like MockK or EasyMock, have no such hook, so you tell cdi-test about their mocks yourself. cdi-test
needs two things: the class of the bean to replace, and the object that receives the calls instead.

``InvocationTargetManager`` (package ``de.hilling.junit.cdi``) does this with two methods:

* ``addMock(Class<T> beanClass, T mock)``: from now on, calls to the bean of ``beanClass`` go to ``mock``.
* ``removeMock(Class<?> beanClass, Object mock)``: stop that again. You only need it to undo a mock within a test,
  because all mocks are removed when the test finishes.

Call ``addMock`` while the test runs: in a ``@BeforeEach`` method, in the test method, or in the ``beforeEach`` of a
JUnit extension registered after ``CdiTestJunitExtension``. You can inject ``InvocationTargetManager`` into the test;
in an extension get it with ``ContextControlWrapper.getInstance().getContextualReference(InvocationTargetManager.class)``.
The same works for a hand-written fake.

This example registers a MockK mock. It is an untested sketch: cdi-test itself is tested with Mockito and
hand-written fakes only.

```kotlin
@ExtendWith(CdiTestJunitExtension::class)
@ExtendWith(MockKExtension::class)
class SampleServiceTest {

    @MockK(relaxed = true)
    lateinit var backendService: BackendService

    @Inject
    lateinit var invocationTargetManager: InvocationTargetManager

    @Inject
    lateinit var sampleService: SampleService

    @BeforeEach
    fun registerMocks() {
        invocationTargetManager.addMock(BackendService::class.java, backendService)
    }

    @Test
    fun storePerson() {
        val person = Person()

        sampleService.storePerson(person)

        verify { backendService.storePerson(person) }
    }
}
```

The limits are the same as for Mockito mocks:

* ``beanClass`` is the class of the bean, or an interface or a superclass of it, as for a mock in a field. The mock
  must be an instance of that type. A call is passed on to the mock as a call of the same method.
* ``addMock`` fails with a ``CdiTestException`` if the mock cannot replace a bean: no bean or several beans have the
  type, the bean comes from a producer, or calls to its class cannot be redirected.
* There can be only one mock per bean class. A second one, from Mockito or from ``addMock``, makes calls to the bean
  fail with a ``CdiTestException``.
* Mockito stays on the class path, because ``CdiTestJunitExtension`` registers its listener with Mockito.

## Test implementations

Mocks are not always the easiest way to create a certain test behaviour. Maybe you want to create a special
implementation of ``BackendService`` and use this in your unit test.

This is actually easy to accomplish with cdi-test. First you annotate your test implementation as
``@ActivatableTestImplementation``:

```java
@ActivatableTestImplementation
public class BackendServiceTestImplementation extends BackendService {
// your implementation
}
```

This implementation is by default not used when "routing" the method calls. You can however enable it in your tests by
just injecting the test implementation in your test. This should be quite natural as you probably have to set up and 
verify the test implementation:

```java
@ExtendWith(CdiTestJunitExtension.class)
@ExtendWith(MockitoExtension.class)
public class ActivateAlternativeForRegularBeanTest {
    @Inject
    private SampleService sampleService;
    @Inject
    private BackendServiceTestImplementation testBackendService;

    @Test
    public void callTestActivatedService() {
        sampleService.storePerson(new Person());
        assertEquals(1, testBackendService.getInvocations());
    }

}
```

Technically it works quite the same way as using mocks.

## Test implementations part II

If there is an ``@ActivatableTestImplementation`` there should also be something that isn't "activatable"?

Yes! If you want to override a certain service in all of your tests you can use ``@GlobalTestImplementation``. This
will _almost always_ be used, except if you override it with a mock.

## Checks of the test set-up

Some mistakes in the set-up of a test would let the test run in a different way than written, for example with the
real bean instead of a mock, and the test might still pass. cdi-test reports these mistakes with a
``CdiTestException`` that says what is wrong and what to do:

* A mock in a field of the test, or given to ``addMock``, that cannot replace the bean behind its type:
    * several beans have the type, so cdi-test cannot tell which one is meant. Mock the class of the bean instead.
    * the bean comes from a producer method or field, or from the container (for example ``BeanManager`` or
      ``Event``). cdi-test can only replace beans of a class.
    * calls to the bean cannot be redirected: its class is final, has a final method that is not private or static,
      has no constructor that the container can call (one without parameters or one with ``@Inject``, not private), is
      annotated with ``@BypassTestInterceptor`` or is in a package that cdi-test never redirects (``java``,
      ``jakarta``, ``org.jboss`` and others).
    * the test also activates an ``@ActivatableTestImplementation`` for the bean.

  If such a mock is only a value for objects you create yourself, create it in the test method instead of in a field.
  Mocks created in the test method, in ``@BeforeEach`` methods, as parameters, in static fields or by Mockito itself
  (deep stubs) are not checked.
* An ``@ActivatableTestImplementation`` that cannot take effect: it names no class to replace (it only implements an
  interface and has no ``value()``), it names an interface, or it names a class that has no bean or whose bean cannot
  be redirected. Two activated test implementations for the same bean are reported too.
* In the test class:
    * ``@PostConstruct`` and ``@PreDestroy`` methods, which are not called. Use ``@BeforeEach`` and ``@AfterEach``.
    * static fields and methods annotated with ``@Inject``, which the container ignores.
    * fields with an annotation that cdi-test turns into ``@Inject`` (for example ``@PersistenceContext`` in
      cdi-test-jee), if the field was not injected. This happens in a test class that is not public, in a ``@Nested``
      class and in a test class with a qualifier. Use ``@Inject`` instead.
* Two tests running at the same time. All tests share one container, so cdi-test runs one test at a time in a JVM. Do
  not enable parallel execution in JUnit; use several JVMs (forks) instead.

## Extending cdi-test

For extensions based on cdi-test you mainly need the following classes:

* Choose the scope for the extension classes:
    * ``@TestScoped`` per test class.
    * ``@TestSuiteScoped`` is global per test run. It is actually a static scope.
* You probably want to annotate classes for extensions with ``@BypassTestInterceptor`` so they
will not be accidendtly routed to mocks or test implementations.
* Often it it necessary to keep track of tests being started and shutdown. This can be done with
cdi-events:
    * ``@TestEvent`` is fired when tests are started and finished, see ``EventType``for details.
    * The junit ``ExtensionContext`` is delivered as the object with the event.

[cdi-test-microprofile](https://github.com/guhilling/cdi-test/tree/main/cdi-test-microprofile) should be a nice example
for a small but hopefully useful extension.

## Feedback and future development

Feedback is always welcome. Feel free to ask for extensions and support for building your own!

## LICENSE

 Copyright 2019 Gunnar Hilling

   Licensed under the Apache License, Version 2.0 (the "License");
   you may not use this file except in compliance with the License.
   You may obtain a copy of the License at

   http://www.apache.org/licenses/LICENSE-2.0

   Unless required by applicable law or agreed to in writing, software
   distributed under the License is distributed on an "AS IS" BASIS,
   WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
   See the License for the specific language governing permissions and
   limitations under the License.
