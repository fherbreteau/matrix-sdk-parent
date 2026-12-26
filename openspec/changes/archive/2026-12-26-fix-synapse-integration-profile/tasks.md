# Tasks

## 1. Profile and Test Fix

- [x] 1.1 In `matrix-test/pom.xml`, move the four `<exclude>` entries of the `synapse-integration` profile into an `<excludes>` element; verify the four classes no longer run under the profile.
- [x] 1.2 In `MatrixServerExtensionTest`, capture the `matrix.synapse.integration` value before each test and restore it afterwards, holding the system-properties resource lock; verify a value set on the command line survives the class.

## 2. Verification

- [x] 2.1 Run `./mvnw -pl matrix-test -am -P synapse-integration test` with Docker; verify the integration tests execute with none skipped.
- [x] 2.2 Run `./mvnw -pl matrix-test -am clean verify`; verify the unit tests pass, the integration tests are skipped and no container is started.
- [x] 2.3 Add a `CHANGELOG.md` line and check that the command in `matrix-test/README.md` is accurate.
