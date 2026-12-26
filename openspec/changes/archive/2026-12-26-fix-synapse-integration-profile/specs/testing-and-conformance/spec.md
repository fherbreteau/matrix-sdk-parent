# Spec Delta

## ADDED Requirements

### Requirement: The Synapse integration profile executes the integration tests
Running the test phase of `matrix-test` with the `synapse-integration` profile MUST execute the Synapse integration tests. Tests that change the profile activation MUST restore its previous value, so that test execution order cannot disable the integration tests.

#### Scenario: The integration profile is run with Docker available
- **WHEN** the documented profile command is run and Docker is available
- **THEN** every Synapse integration test executes and none is skipped

#### Scenario: A test changes or relies on the profile activation
- **WHEN** a test of the extension completes, whether or not it changed the activation property
- **THEN** the property has the value it had before that test

#### Scenario: The default build is run
- **WHEN** the tests are run without the integration profile
- **THEN** the Synapse integration tests are skipped and no container is started
