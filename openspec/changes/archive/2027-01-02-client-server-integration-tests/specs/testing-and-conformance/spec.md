# Spec Delta

## ADDED Requirements

### Requirement: Client-Server endpoint coverage is inventoried
The project MUST keep an inventory of every Client-Server endpoint of its reference specification version. Each entry MUST state either the integration test covering it or why it is not covered. The default build MUST check the inventory without Docker.

#### Scenario: An endpoint of the SDK is missing from the inventory
- **WHEN** the SDK references an endpoint that the inventory does not list and the default build runs
- **THEN** the build fails and names the endpoint

#### Scenario: An entry has no coverage information
- **WHEN** an entry names neither a covering test nor a reason
- **THEN** the default build fails and names the entry

#### Scenario: The SDK does not implement a specification endpoint
- **WHEN** a specification endpoint has no SDK operation
- **THEN** the inventory records it as not implemented

### Requirement: Declared coverage is verified against sent requests
An integration run MUST fail when an endpoint declared as covered by a test class was not requested by it.

#### Scenario: A test stops calling a declared endpoint
- **WHEN** a test class completes without requesting an endpoint the inventory attributes to it
- **THEN** the run fails and names the endpoint

### Requirement: Endpoints of a plain homeserver are integration tested
Every implemented endpoint that a homeserver answers with the baseline test configuration MUST have an integration test that calls it through the SDK public API and checks the observable result. The end-to-end encryption key, to-device and key backup endpoints are included.

#### Scenario: The integration profile is run
- **WHEN** the integration tests run against the pinned Synapse release
- **THEN** each endpoint marked as covered is exercised and its result is checked

#### Scenario: Cross-signing keys are uploaded
- **WHEN** a test uploads cross-signing keys and signatures
- **THEN** the signatures are valid and produced without an additional cryptography dependency

#### Scenario: The homeserver rejects a correct request of the SDK
- **WHEN** a test reveals an SDK defect that is not yet fixed
- **THEN** the test is disabled with a reason and the inventory records the endpoint as a known failure

#### Scenario: A defect leaves the endpoint covered
- **WHEN** a test reveals an SDK defect of an endpoint which another test of the same class still exercises successfully
- **THEN** the test of the defect is disabled with a reason, the endpoint stays covered and the inventory lists the defect

### Requirement: Integration tests do not depend on a fresh server
New integration tests MUST state the server features they need, MUST create their own uniquely named users, rooms and aliases, and MUST NOT assume the server holds no other data.

#### Scenario: Tests run again on the same server
- **WHEN** the integration tests run twice against one server instance
- **THEN** the second run passes without manual cleanup

#### Scenario: The server lacks a needed feature
- **WHEN** a test needs a feature the server does not offer
- **THEN** the test is skipped and the reason names the feature

### Requirement: Every provider pair is exercised against a homeserver
A smoke scenario covering login, room creation, message sending, sync and media transfer MUST run with every supported pair of HTTP transport and JSON codec.

#### Scenario: A provider pair runs the smoke scenario
- **WHEN** the integration tests run
- **THEN** each pair completes the scenario, or the failure names the pair

### Requirement: CI runs the integration tests
The *Build* workflow MUST run the integration tests with the integration profile on pull requests, pushes to the main branch and releases, and MUST fail when one of them fails.

#### Scenario: A pull request breaks an integration test
- **WHEN** CI runs for a pull request whose change makes an integration test fail
- **THEN** the integration job fails

#### Scenario: A release is built
- **WHEN** an integration test fails while a release is being built
- **THEN** nothing is published
