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

### Requirement: Recognized model records expose recursively immutable collection values
The SDK MUST defensively copy and recursively expose collection-valued components of SDK model records as immutable lists, sets, and maps at SDK decoding and conversion boundaries. Copies MUST preserve map iteration order and JSON null elements/values. For registered add-on event-content records, the SDK MUST defensively copy and expose the collections through SDK conversions; it does not require add-on authors' record constructors to enforce immutability for instances they construct directly. Add-on authors SHOULD follow the same defensive-copy convention where practical.

#### Scenario: SDK decodes a model with mutable nested collection input
- **WHEN** the SDK decodes a recognized SDK or registered add-on model record with mutable nested collections
- **THEN** the returned model exposes an immutable collection graph and later input mutation does not change the returned value

#### Scenario: Model collection contains null values
- **WHEN** a recognized model collection contains null elements or values
- **THEN** its immutable copy preserves those nulls and map iteration order

### Requirement: Raw JSON trees and unknown event content are recursively immutable
The SDK MUST expose raw JSON trees and `UnknownEventContent` through recursively immutable maps/lists while preserving insertion order and null values.

#### Scenario: Caller receives unknown event content
- **WHEN** event content cannot be converted to a registered model
- **THEN** the raw unknown content remains ordered, preserves nulls, and rejects mutation

### Requirement: Closed enums expose stable protocol wire values
Every closed model enum MUST have a protocol wire value that is stable and independent of its Java constant name and presentation methods.

#### Scenario: Enum wire value differs from Java name
- **WHEN** a closed enum's protocol token differs from its Java constant name or presentation string
- **THEN** the model exposes the exact stable protocol token for codec use

### Requirement: Public record evolution is compatibility-reviewed
Before a public model record's components change, the SDK MUST assess source, binary, equality, and serialization compatibility and MUST document the chosen evolution strategy.

#### Scenario: Optional field is added to a public record
- **WHEN** a new optional protocol field is considered for an existing public record
- **THEN** the change documents its constructor, accessor, equality, binary, and wire-shape impact and selects a compatible extension strategy
