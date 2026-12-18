# sdk-api-and-models Specification

## Purpose

Defines the Matrix client API and technology-neutral data models exposed to Java applications using the SDK.

## Requirements

### Requirement: Client applications can compose a Matrix client from pluggable providers
Implemented: The SDK SHALL expose a framework-independent client API with configurable authentication, HTTP transport, and JSON codec. The factory explicitly selects authentication; transport and codec may be explicitly supplied or selected through `ServiceLoader` when exactly one provider is present. Multiple discovered transport or codec providers cause client construction to fail unless one is selected explicitly.

#### Scenario: Application builds a client with one installed transport and codec
- **WHEN** an application configures a homeserver and authentication and exactly one transport and codec provider are discoverable
- **THEN** the SDK can build a client using those providers

#### Scenario: Application selects among multiple transport or codec providers
- **WHEN** multiple transport or codec providers are discoverable
- **THEN** the factory requires the application to select the intended implementation explicitly

### Requirement: Matrix payload models remain independent of serialization libraries
Implemented as a model-layer constraint: `matrix-model` types SHALL not use JSON-library annotations or depend on serialization runtimes. Codecs provide the wire mapping, but consistent model wire-name and extra-property behavior across every codec remains incomplete.

#### Scenario: Application uses a model with a supported codec
- **WHEN** an application exchanges a modeled Matrix payload through a codec
- **THEN** the model can be used without serialization-library-specific annotations, subject to the codec's implemented mapping behavior

### Requirement: Event records preserve raw content for on-demand typed conversion
Partially implemented: Event model records SHALL retain event `content` as raw ordered JSON-compatible maps and expose conversion through `EventMapper`. `matrix-core` performs typed conversion on demand; consistent handling of invalid or unknown content and complete model mapping coverage remain incomplete.

#### Scenario: Application reads content from an event
- **WHEN** an application requests typed content using the configured event mapper
- **THEN** known content is converted to its registered model and unknown or unconvertible content is represented as `UnknownEventContent`

### Requirement: Blocking management operations and asynchronous sync are exposed
Implemented: Matrix endpoint management operations SHALL generally be blocking. `Synchronizer` provides a blocking single-call sync and a `CompletableFuture` single-call sync; the transport SPI also exposes asynchronous execution. The SDK does not provide general `CompletableFuture` variants for every management operation.

#### Scenario: Application invokes asynchronous sync
- **WHEN** an application invokes the asynchronous single-call sync operation
- **THEN** its completion is exposed as a JDK `CompletableFuture`

#### Scenario: Application invokes an operation without an asynchronous API
- **WHEN** an operation has no asynchronous public variant
- **THEN** it remains available through its blocking API

### Requirement: Background synchronization loop is not yet implemented
Status: planned, not implemented. The SDK MUST eventually provide a managed loop for repeated `/sync` calls, `since`-token progression, reconnection, rate limiting, and shutdown; the current API offers individual sync requests only.

#### Scenario: Application requests background synchronization
- **WHEN** an application looks for a managed background `/sync` loop
- **THEN** the current SDK does not provide one
