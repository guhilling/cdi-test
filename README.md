[![Build CDI Test](https://github.com/guhilling/cdi-test/actions/workflows/maven.yml/badge.svg)](https://github.com/guhilling/cdi-test/actions/workflows/maven.yml)
[![CodeQL](https://github.com/guhilling/cdi-test/actions/workflows/codeql-analysis.yml/badge.svg)](https://github.com/guhilling/cdi-test/actions/workflows/codeql-analysis.yml)
[![Coverage (Sonar)](https://sonarcloud.io/api/project_badges/measure?project=de.hilling.junit.cdi%3Acdi-test&metric=coverage)](https://sonarcloud.io/dashboard?id=de.hilling.junit.cdi%3Acdi-test)
[![Status (Sonar)](https://sonarcloud.io/api/project_badges/measure?project=de.hilling.junit.cdi%3Acdi-test&metric=alert_status)](https://sonarcloud.io/dashboard?id=de.hilling.junit.cdi%3Acdi-test)
[![Maintainability (Sonar)](https://sonarcloud.io/api/project_badges/measure?project=de.hilling.junit.cdi%3Acdi-test&metric=sqale_rating)](https://sonarcloud.io/dashboard?id=de.hilling.junit.cdi%3Acdi-test)
[![Maven Central](https://img.shields.io/maven-central/v/de.hilling.junit.cdi/cdi-test.svg)](http://search.maven.org/#search|gav|1|g:"de.hilling.junit.cdi"%20AND%20a:"cdi-test")

# cdi-test

cdi-test is a JUnit extension for testing CDI beans. It starts one CDI container (Weld) for all tests and injects
beans into the test classes. In each test you can replace beans by Mockito mocks or by test implementations, without
changing the code of the application.

<!-- unchecked -->
```xml
<dependency>
    <groupId>de.hilling.junit.cdi</groupId>
    <artifactId>cdi-test-core</artifactId>
    <version>6.0.0</version>
    <scope>test</scope>
</dependency>
```

- [Documentation](https://cdi-test.hilling.de), also in [docs](docs/index.md): start with the
  [tutorial](docs/tutorial.md).
- [Migration to 6.0.0](docs/migration.md) and [release notes](RELEASE-NOTES.md)
- [Contributing](CONTRIBUTING.md)

cdi-test is licensed under the [Apache License, Version 2.0](LICENSE).

## Sponsors

JProfiler supports open source projects with its full-featured Java Profiler. Click the JProfiler logo below to learn more.

<a href="https://www.ej-technologies.com/products/jprofiler/overview.html" target="_blank" title="JProfiler">
  <img src="https://www.ej-technologies.com/images/product_banners/jprofiler_large.png" alt="JProfiler">
</a>
<a href="https://www.jetbrains.com/?from=cdi-test" target="_blank" title="JetBrains">
  <img src=".logos/jetbrains-variant-2.svg" alt="JetBrains Logo">
</a>
