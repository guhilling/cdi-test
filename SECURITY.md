# Security policy

## Supported versions

| Version | Security fixes |
|---|---|
| 6.0.x | yes |
| 5.0.x and older | no |

cdi-test is a test library: it belongs in the test scope and should never reach production code. A vulnerability
can still matter, for example in what it reads from the class path or in what it brings in transitively.

## Reporting a vulnerability

Please do not open a public issue. Report it privately through GitHub instead: on the
[Security tab](https://github.com/guhilling/cdi-test/security) of the repository, choose
**"Report a vulnerability"**. You will get an answer there, usually within a week. The fix is published together
with a security advisory once a release with it is out.
