# Proposal

## Why

`./mvnw -pl matrix-test -am -P synapse-integration test`, the documented way to run the Synapse integration tests, reports success while skipping all of them. A green run therefore gives no assurance against a real homeserver.

Two defects combine. The profile lists `<exclude>` entries inside `<includes>`, where Surefire treats them as include patterns, so `MatrixServerExtensionTest` runs with the integration classes. Its cleanup then clears the `matrix.synapse.integration` system property in every test that did not set it first, which disables the integration classes that run later in the same JVM.

## What Changes

- Move the profile's exclusions into `<excludes>`, so that the four mock-based test classes are excluded as intended.
- Make `MatrixServerExtensionTest` restore the property to the value it had before each test.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `testing-and-conformance`: Require the Synapse integration profile to execute the integration tests, and tests to leave the profile activation unchanged.

## Impact

Limited to the `synapse-integration` profile in `matrix-test/pom.xml` and `MatrixServerExtensionTest`. No production code, public API or dependency changes. The default build is unaffected: without the profile the integration tests stay skipped.
