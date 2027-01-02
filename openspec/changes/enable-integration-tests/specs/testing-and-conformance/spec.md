# Spec Delta

## MODIFIED Requirements

### Requirement: Endpoints of a plain homeserver are integration tested
Every implemented endpoint that a homeserver answers with the baseline test configuration MUST have an integration test that calls it through the SDK public API and checks the observable result. The end-to-end encryption key, to-device and key backup endpoints are included. An integration test MUST NOT be disabled, except when it fails because the homeserver does not implement the Matrix specification; SDK defects it reveals MUST be fixed.

#### Scenario: The integration profile is run
- **WHEN** the integration tests run against the pinned Synapse release
- **THEN** each endpoint marked as covered is exercised and its result is checked

#### Scenario: Cross-signing keys are uploaded
- **WHEN** a test uploads cross-signing keys and signatures
- **THEN** the signatures are valid and produced without an additional cryptography dependency

#### Scenario: The homeserver rejects a correct request of the SDK
- **WHEN** a test fails only because the homeserver does not implement the specification
- **THEN** the test is disabled with a reason naming the deviation, and the inventory records the endpoint as a known failure

#### Scenario: A defect leaves the endpoint covered
- **WHEN** such a deviation affects an endpoint which another test of the same class still exercises successfully
- **THEN** the test is disabled with a reason, the endpoint stays covered and the inventory lists the deviation
