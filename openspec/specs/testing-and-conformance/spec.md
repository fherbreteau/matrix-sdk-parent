# testing-and-conformance Specification

## Purpose

Defines the project's shared validation approach for SDK behavior and interchangeable provider implementations.

## Requirements

### Requirement: Provider implementations are validated against shared contracts
Partially implemented: `matrix-tck` MUST provide shared provider contract validation. It contains JSON codec contract tests and a model JSON corpus test, with concrete test classes for Gson, Jackson 2, Jackson 3, and JSON-B, and HTTP transport contract tests (buffered, streaming, and redirect behavior) with concrete test classes for the JDK, OkHttp, and Apache HttpClient 5 transports. The existence of these contracts does not establish that every behavior is covered.

#### Scenario: A JSON codec is exercised by a TCK contract
- **WHEN** one of the concrete codec contract tests is run
- **THEN** the applicable shared JSON behavior is checked for that codec

#### Scenario: An HTTP transport provider is selected
- **WHEN** one of the concrete transport contract tests is run
- **THEN** the applicable shared HTTP behavior is checked for that transport

### Requirement: The project validates changes at multiple levels
Implemented with bounded coverage: The project MUST validate changes at unit and integration levels. Module unit tests and a Testcontainers-backed Synapse extension support selected endpoint integration tests; the Synapse compatibility matrix records coverage limits. These do not establish exhaustive protocol conformance or full coverage of every supported homeserver version. The current matrix notes that v1.18 and v1.19 are not yet testable with Synapse because no release advertises them.

#### Scenario: A module's tests are run
- **WHEN** the module test suite is executed
- **THEN** its configured unit and contract tests validate the covered behavior

#### Scenario: A configured Synapse integration test starts
- **WHEN** Testcontainers is available and an integration test requests a configured Synapse server
- **THEN** the SDK can be exercised against that server's real Client-Server API behavior

#### Scenario: A supported specification version has no matching Synapse release
- **WHEN** the compatibility matrix has no Synapse release advertising that version
- **THEN** the current Synapse tests cannot establish behavior against that version

### Requirement: Shared model conformance verifies collection immutability
The project MUST test recursive defensive immutability at SDK conversion boundaries for recognized model records, registered add-on event content, raw JSON trees, and unknown event content, including map order and null preservation. Add-on constructor immutability remains a recommendation rather than an SDK conformance requirement.

#### Scenario: Model and raw-content immutability contracts run
- **WHEN** model, event-mapper, and codec conformance tests run
- **THEN** mutations are rejected at every exposed collection depth and input mutations do not alter recognized model values

### Requirement: Shared model conformance verifies enum wire contracts
The shared model and codec conformance suite MUST verify stable protocol tokens and consistent unknown-value failures for closed enums across supported providers.

#### Scenario: All providers run closed-enum conformance
- **WHEN** supported codec providers execute the shared closed-enum contract
- **THEN** each emits and accepts the same protocol tokens and rejects unknown values consistently

### Requirement: Model compatibility tests cover public record shape
The project MUST include compatibility checks for public model record constructor and serialized component changes when model evolution is proposed.

#### Scenario: Public record component changes
- **WHEN** a public record component is added, removed, or changed
- **THEN** compatibility tests expose the source/binary and serialized-shape impact for review

### Requirement: Codec TCK verifies cross-provider event mapping parity
The shared codec TCK MUST validate event raw-map ordering, null preservation, raw-tree immutability, model wire-name mapping, extra-property behavior, and consistent event conversion outcomes across all supported providers. Model record immutability MUST be validated by model and event-mapper contract tests.

#### Scenario: Providers run shared event-content contracts
- **WHEN** each supported codec runs the shared event-content TCK
- **THEN** all providers satisfy the same ordered raw-content and conversion behavior for shared fixtures

### Requirement: Shared codec conformance covers provider-specific mapping edge cases
The shared codec TCK MUST cover identifier scalar serialization, exceptional wire names with extra properties, supported nested parameterized records, nullable/primitive Boolean validation, exact enum token matching, preservation of JSON null collection values, and immutable raw JSON tree exposure. Model immutability itself is validated by model contract tests, not by codec-specific collection wrappers.

#### Scenario: Each codec provider runs the extended contract
- **WHEN** a supported JSON provider runs the shared codec TCK
- **THEN** it satisfies the same model-mapping and invalid-value behavior for the shared fixtures

### Requirement: Codec conformance covers supported generic type shapes
The shared codec conformance suite MUST verify generic type preservation and explicit rejection of unsupported parameterized shapes.

#### Scenario: Provider runs parameterized decoding contract
- **WHEN** a codec provider runs the shared conformance suite
- **THEN** supported generic collections and records decode with their requested types and unsupported forms fail explicitly

### Requirement: Codec conformance covers wire and numeric model boundaries
The shared codec conformance suite MUST validate enum wire tokens, absent declared fields with extra-property capture, and exact integral conversion boundaries.

#### Scenario: Provider runs model mapping boundary contract
- **WHEN** a codec provider runs shared model mapping tests
- **THEN** protocol enum tokens, absent optional fields, and invalid integral values follow the shared contract

### Requirement: Shared test-server registry coordinates acquisition and shutdown
The shared test-server registry MUST coordinate acquisitions with shutdown. Acquisitions already in progress when shutdown begins MUST complete registration before shutdown closes their servers; new acquisitions during shutdown MUST fail clearly. After all servers are closed and removed, the registry MUST reopen for a later JUnit session.

#### Scenario: In-progress server acquisition overlaps shutdown
- **WHEN** a server factory call began before `closeAll()` starts and completes while shutdown is in progress
- **THEN** the server is registered, closed by that shutdown, and not returned as a live server after closure

#### Scenario: New server acquisition begins during shutdown
- **WHEN** a test requests a server after registry shutdown has begun
- **THEN** acquisition fails deterministically instead of returning or registering a server

#### Scenario: New JUnit session acquires after prior shutdown
- **WHEN** `closeAll()` has completed and a later session requests a server
- **THEN** the registry is open and creates or reuses a live server for that session

### Requirement: Failed test-server construction cleans generated configuration
Test-server construction MUST delete its temporary configuration directory on every unsuccessful exit after directory creation, including failures during container creation/configuration and failures before startup. Cleanup failures MUST be suppressed on the original construction failure.

#### Scenario: Container factory or configuration fails before startup
- **WHEN** container creation or configuration fails after a temporary directory has been created
- **THEN** any created container is closed, the directory and generated registration files are deleted, and the original failure remains primary

#### Scenario: Container startup or user creation fails
- **WHEN** container startup or test-user creation fails
- **THEN** the container is closed, the temporary directory is deleted, and cleanup failures are suppressed on the original exception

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

### Requirement: The codec TCK covers namespaced Matrix keys
The shared codec TCK MUST verify, for every provider, the exact JSON keys of each record that has a component standing for a namespaced `m.` key.

#### Scenario: Provider runs the contract
- **WHEN** a codec runs the shared contract tests
- **THEN** a component written or read under another spelling fails them

### Requirement: Server compatibility behavior is tested against advertised versions
The project MUST provide integration tests that derive server-version behavior from the homeserver's `/versions` response and record when no reference image covers a target specification version.

#### Scenario: Compatibility integration test starts a reference homeserver
- **WHEN** a compatibility test starts a configured reference server
- **THEN** it reads the server's advertised versions and validates applicable version-aware behavior

#### Scenario: No reference server advertises a target version
- **WHEN** the compatibility matrix has no image advertising the target version
- **THEN** the limitation is documented and the test does not claim coverage for that version

### Requirement: Internal test modules are not published
The release build SHALL NOT include `matrix-test` or `matrix-tck` in the Maven Central publication.

#### Scenario: Release bundle is built
- **WHEN** the project is deployed with the `release` profile
- **THEN** the publication bundle contains no `matrix-test` or `matrix-tck` artifact
- **AND** it contains the parent POM, the model, the core, the HTTP transports and the JSON codecs

### Requirement: Snapshots of main are published to GitHub Packages
Each successful build of a push to `main` with a snapshot project version SHALL publish that commit's artifacts to the GitHub Packages Maven registry of the repository, with their source and Javadoc jars, without `matrix-test` or `matrix-tck`. It SHALL NOT change the Maven Central publication.

#### Scenario: Build of main succeeds
- **WHEN** the build of a push to `main` succeeds and the project version ends with `-SNAPSHOT`
- **THEN** the parent POM, the model, the core, the HTTP transports and the JSON codecs of that commit are deployed to GitHub Packages
- **AND** each published jar module comes with its source and Javadoc jars

#### Scenario: Build is not a successful build of main
- **WHEN** the build fails, is cancelled, or runs for a pull request or a release tag
- **THEN** nothing is deployed to GitHub Packages

#### Scenario: Main carries a release version
- **WHEN** the build of the release preparation commit succeeds
- **THEN** nothing is deployed to GitHub Packages

### Requirement: GitHub releases attach the jars of the published modules
The release workflow SHALL attach the main, source and Javadoc jars of `matrix-model`, `matrix-core`, the HTTP transports and the JSON codecs to the GitHub release, and no jar of `matrix-test` or `matrix-tck`.

#### Scenario: A release tag is published
- **WHEN** the release workflow creates the GitHub release
- **THEN** its assets hold the three jars of each published jar module
- **AND** none of `matrix-test` or `matrix-tck`

### Requirement: Tests do not depend on the scheduling of asynchronous startup
Implemented for the closing of injected Apache clients: a test that checks the state of a component started on another thread MUST first wait for an observable effect of that start.

#### Scenario: Closing injected Apache clients is verified
- **WHEN** the test of closing an Apache transport with injected clients runs
- **THEN** it completes an asynchronous request before checking that the I/O reactor is active, and after two calls to `close()` it checks that both clients are shut down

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
