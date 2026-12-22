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
- Java 17 or newer and Maven 3.9.2 or newer.

Steps:

1. `main` is green, and `RELEASE-NOTES.md` describes the release.
2. `mvn release:prepare` sets the version, tags and pushes.
3. `mvn release:perform` builds the tag with the `release` profile, signs it and uploads one bundle with the four
   published modules and the parent. The integration tests are skipped (`skipPublishing` in `integration-tests/pom.xml`).
4. The portal validates the deployment and publishes it (`central.autoPublish` in `pom.xml`); after some minutes
   it is on Maven Central. A published release cannot be taken back. To check a release first, run step 3 as
   `mvn release:perform -Darguments=-Dcentral.autoPublish=false`: the deployment then waits under "Deployments" at
   https://central.sonatype.com. Check the list of components and that validation passed, then press "Publish", or
   "Drop" to discard it.
5. Create the GitHub release from the tag with the text from `RELEASE-NOTES.md`.

There is no dry run that builds the bundle without uploading it: `-DskipPublishing=true` on the command line skips
every module. Step 4 is the check.
