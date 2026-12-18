# json-codecs Specification

## Purpose

Defines technology-specific JSON providers that translate between Matrix wire payloads and the SDK's technology-neutral model types.

## Requirements

### Requirement: JSON codecs implement a shared provider contract
Implemented: The SDK MUST provide Jackson 2, Jackson 3, Gson, and JSON-B providers that implement the core JSON codec SPI and are registered for provider discovery.

#### Scenario: Application uses one installed codec
- **WHEN** an application builds a client with one compatible JSON codec installed
- **THEN** the client uses that codec to encode requests and decode responses

#### Scenario: Application has multiple codecs
- **WHEN** multiple codecs are available
- **THEN** the application can select a codec explicitly

### Requirement: Event content conversion supports typed decoding on demand
Partially implemented: the core event mapper performs on-demand typed conversion, and all four providers implement generic typed decoding. Jackson 2 and Jackson 3 use the core model mapper for shared model conventions. Gson and JSON-B retain provider-local conversions; cross-provider model wire-name and extra-property behavior is not yet consistent. The SDK MUST support typed on-demand conversion through the event mapper.

#### Scenario: Application converts raw event content to a requested model
- **WHEN** an application requests typed conversion of event content through the event mapper
- **THEN** the retained raw content is converted on demand, with provider-specific decoding and known gaps in consistency still possible

### Requirement: Codecs apply the shared request and Canonical JSON serialization modes
Implemented: `matrix-core` provides `CanonicalJsonWriter` and `JsonSerializationMode`; Jackson 2, Jackson 3, Gson, and JSON-B all use the shared writer for request and strict Canonical JSON modes. The codecs MUST honor the selected mode. Core selects strict mode for applicable event and signed-object payloads, while ordinary request bodies may allow finite fractional values. Complete model wire-name/extra-property consistency remains incomplete.

#### Scenario: Provider serializes a regular request or strict payload
- **WHEN** core requests serialization in request or Canonical JSON mode
- **THEN** all four providers serialize through the shared writer using the selected mode

#### Scenario: Serialization requires unsupported model mapping
- **WHEN** a model uses wire-name or extra-property behavior not handled consistently by every provider
- **THEN** provider interoperability is not guaranteed
