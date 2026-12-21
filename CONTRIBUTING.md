# Enhancement proposals and bug reports are always welcome!

- Please tell me what is missing and what you are missing in cdi-test!
- For bug reports please create a test case as pull request.
- For enhancements see the template for issues.
- Check for open issues first: https://github.com/guhilling/cdi-test/issues

Be aware that:
- I'm mostly doing this work in my free time.
- It can take some time to resolve issues.
- Pull requests are welcome.

# Releasing

Releases go to Maven Central through the [Central Portal](https://central.sonatype.com) with the
`central-publishing-maven-plugin`. The integration tests are not published.

What you need:

- A server `central` in `~/.m2/settings.xml` with a user token generated in the portal.
- A GPG key for signing; the `release` profile signs all artifacts.
- Java 17 or newer and Maven 3.6 or newer.

Steps:

1. `main` is green, and `RELEASE-NOTES.md` describes the release.
2. Optional dry run that builds and signs the bundle without uploading it:
   `mvn -Prelease deploy -DskipPublishing=true`. The bundle is in `target/central-publishing/`.
3. `mvn release:prepare` sets the version, tags and pushes.
4. `mvn release:perform` builds the tag with the `release` profile and uploads one bundle. The plugin waits until
   the portal has validated it and then publishes it (`autoPublish`); a published release cannot be taken back.
5. Create the GitHub release from the tag with the text from `RELEASE-NOTES.md`.
