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
Implemented: the core event mapper converts event content on demand without relying on a JSON provider, and all four providers implement generic typed decoding through the shared binding in `matrix-core`. The SDK MUST support typed on-demand conversion through the event mapper.

#### Scenario: Application converts raw event content to a requested model
- **WHEN** an application requests typed conversion of event content through the event mapper
- **THEN** the retained raw content is converted on demand, with the same conversion rules whichever codec decoded the response

### Requirement: Codecs apply the shared request and Canonical JSON serialization modes
Implemented: `matrix-core` provides `CanonicalJsonWriter` and `JsonSerializationMode`; Jackson 2, Jackson 3, Gson, and JSON-B all use the shared writer for request and strict Canonical JSON modes. The codecs MUST honor the selected mode. Core selects strict mode for applicable event and signed-object payloads, while ordinary request bodies may allow finite fractional values.

#### Scenario: Provider serializes a regular request or strict payload
- **WHEN** core requests serialization in request or Canonical JSON mode
- **THEN** all four providers serialize through the shared writer using the selected mode

### Requirement: Codecs delegate typed collection immutability to model conversion
Codecs MUST preserve JSON nulls and map order while parsing. When values are converted into recognized model records, the model/conversion boundary MUST expose their collections as recursive defensive immutable copies. Raw JSON trees exposed to callers MUST be recursively immutable as well.

#### Scenario: Codec constructs a model with nested collections
- **WHEN** a codec decodes JSON into a recognized model record with nested collection components
- **THEN** the returned model exposes immutable defensive copies preserving null values and map order

#### Scenario: Codec returns a raw JSON tree
- **WHEN** a codec exposes a raw map/list tree rather than a recognized model record
- **THEN** the exposed tree is recursively immutable and preserves JSON null values and map insertion order

### Requirement: Codecs use stable model enum wire values
Every JSON codec MUST serialize and deserialize closed model enums using their explicit stable protocol wire values, independent of Java naming and presentation conventions.

#### Scenario: Provider processes an enum with a custom protocol token
- **WHEN** a codec serializes or deserializes a model enum whose protocol token differs from its constant name
- **THEN** it emits or accepts the protocol token consistently

### Requirement: Unknown closed-enum values fail consistently
JSON codecs MUST fail explicitly and consistently when decoding an unknown value of a closed specification enum; they MUST NOT silently map it to an unrelated enum value.

#### Scenario: Server returns a value not in the SDK enum
- **WHEN** a codec decodes a token not defined by the closed enum
- **THEN** decoding fails through the documented codec error contract

### Requirement: JSON providers share model wire-name, extra-property, and immutable raw-tree behavior
All supported JSON providers MUST exhibit the same model wire-name mapping and `otherProperties` flattening/capture behavior. Raw event trees exposed by the SDK MUST be recursively immutable while preserving map order and JSON null values.

#### Scenario: Model contains an exceptional wire name and extra properties
- **WHEN** a model's JSON key differs from the default naming convention and contains extra properties
- **THEN** every supported codec reads and writes the same wire names and preserves the extra properties

### Requirement: Event content conversion has consistent known and unknown outcomes
JSON providers and the core event mapper MUST preserve raw event content and produce consistent typed conversion outcomes for known, unknown, invalid, redacted, and discriminator-based content.

#### Scenario: Known event content is valid
- **WHEN** registered event content matches its model
- **THEN** on-demand conversion returns the registered model

#### Scenario: Event type is unknown or known content is invalid
- **WHEN** content has an unknown event type or cannot satisfy its registered model
- **THEN** the mapper retains the type and raw content as unknown content without failing response decoding

### Requirement: JSON codec failures use the shared codec exception contract
A JSON codec MUST report blocking serialization and parsing failures as `CodecMatrixException`, using an appropriate SDK or Matrix error code and preserving the cause without including sensitive payload contents in the message.

#### Scenario: Serialization cannot represent a value
- **WHEN** a value cannot be serialized under the selected mode
- **THEN** the codec throws `CodecMatrixException` with the applicable code and original cause

#### Scenario: Response JSON cannot be parsed or mapped
- **WHEN** JSON is malformed or cannot be mapped to the requested model
- **THEN** the codec throws `CodecMatrixException` with an SDK bad-response code and original cause

### Requirement: JSON providers use shared model conversion semantics
All JSON providers MUST exhibit the same model-conversion behavior for SDK identifiers, explicit wire-name mappings, record components, and flattened/captured extra properties, while retaining provider-specific JSON tree parsing and scalar adapters. Reuse of a particular shared mapper implementation is not required.

#### Scenario: Identifier is serialized
- **WHEN** a model identifier such as `UserId` is serialized
- **THEN** every provider emits its wire string as a JSON scalar rather than an object

#### Scenario: Model has an exceptional wire name and extra properties
- **WHEN** a record component has an explicit wire-name exception and the record captures extra properties
- **THEN** providers map the declared key to the component and preserve only unmatched keys as extras

### Requirement: Parameterized JSON decoding supports the shared generic model contract
JSON providers MUST decode supported parameterized collections, maps, nested generic fields, and parameterized records using the complete requested type, and MUST reject invalid values rather than silently coercing them.

#### Scenario: Caller requests a nested parameterized record
- **WHEN** a caller requests a supported `TypeRef` containing nested collections or a parameterized record
- **THEN** the provider decodes the complete target type with its model mapping semantics

#### Scenario: Boxed Boolean target receives JSON null
- **WHEN** JSON null is supplied for a boxed `Boolean` target
- **THEN** decoding returns null

#### Scenario: Primitive Boolean target receives JSON null
- **WHEN** JSON null is supplied for a primitive `boolean` target
- **THEN** decoding fails explicitly

#### Scenario: Boolean target receives a string or number
- **WHEN** a JSON string or number is supplied for a Boolean target
- **THEN** decoding fails explicitly rather than converting the value to false

### Requirement: Closed enum decoding uses exact stable wire tokens consistently
All JSON providers MUST apply one shared exact-token rule for closed enums and MUST NOT accept alternate values through provider-specific case-insensitive fallbacks.

#### Scenario: Enum input differs only by case from its declared token
- **WHEN** a JSON enum value differs in case from every declared wire token
- **THEN** all providers reject it consistently under the codec error contract

### Requirement: Gson provider constructor is documented
The Gson provider MUST expose a documented public no-argument constructor for `ServiceLoader` use.

#### Scenario: Javadoc is generated for Gson provider
- **WHEN** module Javadocs are generated
- **THEN** the public provider constructor produces no default-constructor documentation warning

### Requirement: Providers convert scalar targets consistently
All JSON providers MUST apply the same conversion rules to scalar targets and MUST decode byte input as UTF-8.

#### Scenario: Standalone empty room alias
- **WHEN** an empty JSON string is decoded as a standalone `RoomAlias`
- **THEN** decoding fails explicitly

#### Scenario: Empty alias field inside a record
- **WHEN** the `alias` field of a record is an empty string
- **THEN** the field is read as absent

#### Scenario: Integral decimal for an integer value
- **WHEN** `1.0` is decoded as an integer call version or push value
- **THEN** it is accepted as the integer 1

#### Scenario: Fractional value for an integer value
- **WHEN** `1.5` is decoded as a call version or push value
- **THEN** decoding fails explicitly

#### Scenario: Non-numeric input for a decimal target
- **WHEN** a non-number is decoded as `float`, `double` or `BigDecimal`
- **THEN** decoding fails explicitly

### Requirement: Codecs enforce strict serialization only for designated payloads
A JSON codec MUST apply Canonical JSON restrictions when the caller selects strict mode and MUST preserve the permitted numeric behavior of ordinary request mode.

#### Scenario: Fractional number in strict payload
- **WHEN** a strict payload contains a fractional number forbidden by Canonical JSON
- **THEN** serialization fails explicitly rather than emitting a non-canonical value

#### Scenario: Fractional number in ordinary request
- **WHEN** an ordinary request permits a finite fractional number
- **THEN** serialization does not reject it merely because strict mode exists

### Requirement: Parameterized decoding preserves requested type semantics
A JSON codec MUST decode supported parameterized types according to the complete requested type and MUST reject unsupported type shapes explicitly instead of falling back to a mapping path with different semantics.

#### Scenario: Supported parameterized collection or record
- **WHEN** a caller requests a supported parameterized type
- **THEN** decoding preserves the requested raw and generic types and applies the codec's normal model mapping

#### Scenario: Generic array or concrete collection class
- **WHEN** a caller requests a generic array, or a collection or map class the codec cannot build
- **THEN** decoding returns the requested runtime type or fails with the codec exception, never a `ClassCastException`

#### Scenario: Unsupported parameterized type shape
- **WHEN** a caller requests an unsupported parameterized type
- **THEN** decoding fails explicitly without silently using raw or alternate tree conversion semantics

### Requirement: Enum wire values are independent of presentation methods
A JSON codec MUST encode and decode closed-enum protocol values using a stable explicit wire value rather than an overridable presentation method.

#### Scenario: Enum has a protocol token distinct from its constant name
- **WHEN** a model enum constant has an explicit protocol token different from its Java name or `toString()`
- **THEN** serialization emits and deserialization accepts that protocol token

#### Scenario: Enum has no declared wire value
- **WHEN** an enum that declares no wire value is serialized or requested
- **THEN** the codec fails explicitly in both directions

### Requirement: Extra-property capture excludes all declared model fields
A JSON codec MUST treat every declared model wire property as known even when the property is absent from the input object.

#### Scenario: Optional declared property is absent
- **WHEN** an object has an extra-properties map and omits a declared optional property
- **THEN** that property remains absent from the typed component and is not captured as an extra property

### Requirement: Numeric conversion rejects inexact or out-of-range values
A JSON codec MUST validate numeric token kind, exact integrality, and target range before converting a JSON number to an integral target type.

#### Scenario: Fractional value requested as an integer
- **WHEN** a JSON number with a fractional part is requested as an integral type
- **THEN** decoding fails explicitly rather than truncating or rounding it

#### Scenario: Fractional or oversized value in a record field
- **WHEN** an integer-valued record component receives a fractional or out-of-range number
- **THEN** decoding fails explicitly rather than truncating or overflowing

#### Scenario: Huge exponent
- **WHEN** a number with a very large exponent is requested as an integral type
- **THEN** decoding rejects it without first expanding all its digits

#### Scenario: Value exceeds target integer range
- **WHEN** a JSON integer is outside the requested integral type's range
- **THEN** decoding fails explicitly rather than overflowing

### Requirement: Scalar-record and timestamp conversions are schema-scoped
A JSON codec MUST limit scalar-record and numeric timestamp special handling to explicitly identified SDK types or schema-defined fields.

#### Scenario: Arbitrary one-component record is requested from a scalar
- **WHEN** a caller requests a non-identifier one-component record from a JSON scalar
- **THEN** the codec does not infer identifier semantics or force access to an arbitrary record constructor

#### Scenario: Numeric timestamp record component
- **WHEN** a number is decoded into an `Instant` component of a record
- **THEN** it is read as milliseconds since the Unix epoch, the unit of Matrix timestamps

#### Scenario: Timestamp record component is serialized
- **WHEN** a record with an `Instant` component, alone or in a container, is serialized
- **THEN** the timestamp is written as an integer number of milliseconds since the Unix epoch

#### Scenario: Numeric timestamp target has no declared unit
- **WHEN** a numeric value is decoded for an `Instant` without a schema-defined epoch unit
- **THEN** the codec does not silently assume milliseconds

### Requirement: Typed decoding avoids unnecessary duplicate object graphs
A JSON codec MUST avoid materializing both a complete generic JSON tree and a complete typed result for ordinary typed responses when a direct typed path can preserve the same model semantics. When no such path preserves them, the decision and the measured memory cost MUST be recorded in the architecture documentation.

#### Scenario: Large typed response is decoded
- **WHEN** a large response is decoded into an ordinary typed model
- **THEN** decoding either uses a path that avoids retaining two complete object graphs, or follows a recorded decision that no such path preserves the model semantics

### Requirement: Parameterized decoding preserves type information and reports unsupported providers
Core operations that require parameterized JSON decoding MUST retain and use the complete type token. Providers that do not support the requested parameterized type MUST fail explicitly rather than silently decoding as a raw type; provider requirements for core operations using parameterized decoding MUST be documented and tested.

#### Scenario: Provider supports parameterized decoding
- **WHEN** a core operation requests a value with generic arguments from a provider that supports parameterized decoding
- **THEN** decoding uses the complete requested type

#### Scenario: Provider does not support parameterized decoding
- **WHEN** a core operation requiring generic decoding is used with a provider that lacks that support
- **THEN** the incompatibility is explicitly reported without erasing generic type information

#### Scenario: Existing provider implements only class-based decoding
- **WHEN** an existing provider is used for a class-based operation
- **THEN** the provider remains usable without requiring parameterized decoding support

#### Scenario: Core operation requires parameterized decoding
- **WHEN** a core operation requires a parameterized response type
- **THEN** provider documentation and conformance tests identify that requirement and the operation fails explicitly with an unsupported provider

### Requirement: Codecs convert typed map keys to and from wire names
Every codec SHALL write identifier, key identifier and protocol enum map keys as their exact Matrix string form, and SHALL restore the requested key type when decoding. A key that is not valid for its type MUST fail with the shared codec exception.

#### Scenario: Nested signatures are round-tripped
- **WHEN** device keys with signatures indexed by user ID and key identifier are serialized and decoded
- **THEN** the JSON names are the user ID and `<algorithm>:<key_identifier>`, and the decoded value equals the original

#### Scenario: Key counts indexed by algorithm
- **WHEN** a map indexed by key algorithm is serialized or decoded
- **THEN** its JSON names are the algorithm wire values

#### Scenario: Invalid key identifier
- **WHEN** a key identifier has no algorithm separator or an algorithm that is not an exact wire value
- **THEN** decoding fails with the shared codec exception

#### Scenario: Unsupported key type
- **WHEN** a map with a key that has no defined wire form is serialized
- **THEN** serialization fails with the shared codec exception

### Requirement: Codecs convert unsigned and signed one-time keys
Every codec SHALL write an unsigned key as a JSON string and a signed key as an object holding `key`, `signatures` and, when set, `fallback`, and SHALL decode both forms.

#### Scenario: Signed fallback key is uploaded
- **WHEN** a signed key marked as fallback is serialized
- **THEN** the JSON object holds `key`, `signatures` and `fallback`

#### Scenario: Claimed keys are decoded
- **WHEN** a response holds a string key and an object key
- **THEN** they decode as an unsigned and a signed key respectively

### Requirement: Unknown event content serializes as its raw content
Every codec SHALL write an unknown event content as its raw content object, wherever it appears in a payload.

#### Scenario: Custom content is nested in a to-device body
- **WHEN** an unknown content of a custom type is serialized inside the recipient maps
- **THEN** the JSON value holds only the raw content, with no `type` or `content` wrapper

### Requirement: Codecs keep the naming of application records
The namespaced-key rules MUST NOT change how a record defined outside the SDK model is read or written.

#### Scenario: Application record has a component starting with m
- **WHEN** an application record with a `mValue` component holding no value is serialized
- **THEN** the JSON holds `"m_value": null`, as before

### Requirement: Codecs map namespaced Matrix keys exactly
Every JSON codec and the event mapper MUST read and write each record component of the SDK model that stands for a namespaced `m.` key under exactly that key, and MUST NOT read another spelling as that component.

#### Scenario: Message with mentions, relation and new content is round-tripped
- **WHEN** a message holding `m.mentions`, `m.relates_to` with `m.in_reply_to`, and `m.new_content` is decoded and serialized again
- **THEN** the components are filled, none of these keys is in `otherProperties`, and the written keys are the same

#### Scenario: Capabilities and room summary are decoded
- **WHEN** a response holds `m.` capabilities or an `m.` room summary
- **THEN** the corresponding components are filled

#### Scenario: Another spelling is received
- **WHEN** an object holds `m_mentions` or `mMentions`
- **THEN** the mentions component stays absent and the key is kept in `otherProperties`

#### Scenario: Unprefixed key with the same component name
- **WHEN** a login flow holds `get_login_token`
- **THEN** it is read and written without the `m.` prefix

### Requirement: Codecs omit absent namespaced keys
Every JSON codec MUST leave out an absent `m.` component of an SDK model record, and an empty `m.new_content`.

#### Scenario: Plain text message is serialized
- **WHEN** a text message without mentions, relation or new content is serialized
- **THEN** the JSON holds no `m.mentions`, `m.relates_to` or `m.new_content` key

### Requirement: Codecs omit unset components of SDK records
Every JSON codec MUST leave out an unset component of a record defined by the SDK, at any depth. It MUST write `null` for a component the specification requires even when `null`, for a value that stands for an explicit JSON `null`, for a map entry and for a list element. Records defined outside the SDK MUST keep writing unset components as `null`.

#### Scenario: Request body with unset optional fields
- **WHEN** a room creation or registration request is serialized with only some fields set
- **THEN** the JSON holds only the set fields

#### Scenario: Pusher deletion
- **WHEN** a pusher request with no kind is serialized
- **THEN** the JSON holds `"kind": null` and no other unset field

#### Scenario: Explicit null values
- **WHEN** the preference to use no identity server, or a null push value, is serialized
- **THEN** its key is present with the JSON value `null`

#### Scenario: Null inside a map or list
- **WHEN** event content or extra properties hold a `null` entry, or a list holds a `null` element
- **THEN** the entry or element is written as `null`

### Requirement: Codecs write and read scalar unions as scalars
Every JSON codec MUST write a string, integer or boolean push value, a call version and an identity server URL as the JSON scalar it holds, not as an object.

#### Scenario: Scalar union is round-tripped
- **WHEN** a push value, a call version of either type or an identity server URL is serialized and decoded, alone or inside a record
- **THEN** the JSON holds the scalar and the decoded value equals the original

### Requirement: Codecs write and read push actions in their wire form
Every JSON codec and the event mapper MUST represent the notify action as the string `notify` and a tweak action as an object with `set_tweak` and, when present, `value`.

#### Scenario: Actions are round-tripped
- **WHEN** a list holding a notify action and tweak actions with a string value, a boolean value and no value is serialized and decoded
- **THEN** the JSON is `["notify",{"set_tweak":…,"value":…},…]` without a `value` key for the tweak that has none, and the decoded list equals the original

#### Scenario: Push rules account data is converted
- **WHEN** the event mapper converts `m.push_rules` content holding actions
- **THEN** it returns the typed content

#### Scenario: Unrecognised action
- **WHEN** a codec decodes an action that is neither specified nor historical
- **THEN** decoding fails with the shared codec exception

### Requirement: Historical push actions are ignored
Every JSON codec and the event mapper MUST remove `dont_notify` and `coalesce` from the lists of actions they read.

#### Scenario: Rule with only a historical action
- **WHEN** a rule with the actions `["dont_notify"]` is decoded
- **THEN** its actions are empty
