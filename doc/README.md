# Documentation

What cdi-test is and how to add it is in the [README](../README.md). The pages, in reading order:

- [Tutorial](tutorial.md): four tests in about ten minutes. Start here.
- [Life cycle and scopes](scopes.md)
- [Mocks and test implementations](mocks.md)
- [Persistence](persistence.md) with `cdi-test-jpa`
- [Configuration](configuration.md) with `cdi-test-microprofile`
- [Extending cdi-test](extending.md): test events, own extensions, other mocking frameworks
- [Limits](limits.md)
- [Migration to 6.0.0](migration.md)

The changes of each release are in the [release notes](../RELEASE-NOTES.md).

## When to use it

For many fast unit and component tests of a CDI or Jakarta EE application, with its real beans, some replaced.
[Weld JUnit](https://github.com/weld/weld-testing) instead starts a new container for each test with the beans you
list; [Arquillian](https://arquillian.org) deploys a test archive to an application server.

## Requirements

- Java 17 or newer.
- Jakarta EE 11: CDI 4.1 with Weld 6. For persistence: Jakarta Persistence 3.2 with Hibernate 7 or EclipseLink 5.
- JUnit 6 and Mockito 5.
- For configuration: MicroProfile Config 3.1.

Projects on Jakarta EE 10 stay on cdi-test 5.0.x, projects on Jakarta EE 9 on 4.x.

## About these pages

The pages are the Markdown files in `doc/`. `.github/scripts/build-site.py` turns them and the root `README.md` into
the site at [cdi-test.hilling.de](https://cdi-test.hilling.de); the workflow *Pages* publishes it from `main`. The
sidebar lists the pages in the order of the list above, and the build fails on a page that the list leaves out and on
a link that leads nowhere.

Each code block starts with a comment on the line before it. `<!-- snippet: path#name -->` says that the block is a
copy of the region between `tag::name[]` and `end::name[]` in that file; the test `DocumentationTest` in
`integration-tests/docs-examples` fails when the two differ. `<!-- unchecked -->` marks a block that is not compared;
Java blocks always name their source. Inside a list, indent a code block by four spaces, or the site takes it out of
the list.
