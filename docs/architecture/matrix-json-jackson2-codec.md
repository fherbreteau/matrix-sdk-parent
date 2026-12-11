# Jackson 2 JSON codec implementation plan

Status: implemented in `matrix-json-jackson2`
Scope: Jackson 2 implementation of `JsonCodec`

## Goal

Implement a Jackson 2-backed `JsonCodec` in the existing `matrix-json-jackson2` Maven module. The implementation must be a thin adapter around the Jackson 2 databind library, registered through `ServiceLoader`, and remain behaviorally consistent with the other planned codecs through the shared TCK.

The module is the correct implementation location: do not add Jackson dependencies or serialization annotations to `matrix-model` or `matrix-core`. Keep the implementation independent of Micrometer, OpenTelemetry, HTTP transport implementations, and Jackson 3.

## Current contracts and constraints

Consume the current public SPI in `matrix-core/src/main/java/io/github/fherbreteau/matrix_client/core/codec/JsonCodec.java`:

- `deserialize(String, Class<T>)` remains the abstract entry point for class targets;
- `deserialize(String, TypeRef<T>)` is a default overload that delegates to the class method when the captured type is a `Class<?>`, and otherwise throws `UnsupportedOperationException`;
- `serialize(T)` remains unchanged.

`TypeRef<T>` is in `matrix-core/src/main/java/io/github/fherbreteau/matrix_client/core/codec/TypeRef.java`. It exposes the captured JDK `Type` via `type()`, supports anonymous-subclass capture and `TypeRef.of(Class<T>)` / `TypeRef.of(Type)`, and rejects unresolved type variables. This is the accepted dependency-free generic type token in [generic-deserialization-types.md](./generic-deserialization-types.md).

Jackson 2 must override `deserialize(String, TypeRef<T>)` and decode the full captured type; relying on the compatibility default would reject parameterized lists/maps. The implementation of `deserialize(String, Class<T>)` should share the same conversion path (for example by delegating to `TypeRef.of(type)`) rather than duplicating mapper behavior. Do not change the SPI in this module.

The accepted event-content design also calls for UTF-8 `byte[]` overloads and canonical-serialization strictness signaling; those are not present in the current `JsonCodec` interface. Treat them as coordinated future SPI changes, not as methods to invent locally in the Jackson 2 module.

The codec requirements are:

- decode Matrix model records without serialization annotations in `matrix-model`;
- map snake_case JSON keys to Java camelCase record components, while respecting known camelCase JSON keys and model-specific exceptions;
- decode record constructors, nested records, lists, arrays, maps, enums, `URI`, `Instant`, `Duration`, and SDK identifiers such as `UserId`, `RoomId`, and `DeviceId`;
- ignore unknown object fields unless they are explicitly captured in `otherProperties` or another extensible map component;
- preserve JSON object insertion order at every level, including event content raw maps;
- preserve open enum-like values as modeled strings and honor only the closed enum values in the model;
- decode event contents as ordered `Map<String, Object>` values, with nested maps/lists and JSON scalar/null values, not as polymorphic event records;
- serialize records and plain maps without exposing an `otherProperties` component as a literal JSON property; flatten its entries alongside record components;
- write each serialized request body in Matrix Canonical JSON form, using the public Canonical JSON utility in `matrix-core` if available;
- reject invalid/unrepresentable values with the shared `CodecMatrixException` conventions rather than leaking Jackson exceptions.

Current implementation note: the provider performs Jackson-tree parsing and provider-specific scalar conversion, while shared model-to-neutral-tree serialization and Matrix wire-name conversion are implemented by [`ModelJsonMapper`](./shared-json-model-mapping.md) in `matrix-core`. The provider uses the shared Canonical JSON writer. The remaining cross-provider model mapping and codec parity work is tracked in [shared JSON model mapping](./shared-json-model-mapping.md).

The Matrix Canonical JSON rules and scope are defined in the [event-content-typing decisions](./event-content-typing.md#serialization-matrix-canonical-json). The current core SPI exposes only `serialize(T)`, with no strict-versus-general body context and no shared public Canonical JSON utility is implemented. Consequently, the current Jackson 2 implementation writes compact, deterministically ordered JSON and accepts finite fractions, but cannot enforce the accepted distinction between strict room-event/signed-object values and general request bodies. Treat this as a core prerequisite before claiming full compliance; do not mistake the current implementation for completion of that accepted serialization design.

## Public API and compatibility

Add only the implementation class and its service registration in this module. Do not add public API to `matrix-core` or `matrix-model` here.

1. **Existing code:** existing source continues to use `JsonCodec`; the module adds an implementation provider. Existing providers that only implement `deserialize(String, Class<T>)` remain link-compatible through the default `TypeRef<T>` overload, but parameterized targets fail explicitly until that provider overrides the overload.
2. **Serialization:** the implementation must satisfy the common codec contract and canonical output rules; no model serialization shape changes are allowed.
3. **Binary compatibility:** the core added `deserialize(String, TypeRef<T>)` as a default method, so it does not force existing provider binaries to implement a new abstract method. Jackson 2 must override it for full generic decoding. If the SPI is extended for bytes or strict serialization mode, land and compatibility-review that coordinated change first.
4. **Extension:** do not add a Jackson-specific extension SPI without an accepted architecture decision. Generic records, maps, and the shared SPI must support SDK and add-on model types where possible.

## Implementation steps

### 1. Prerequisite contract decisions

Before coding, verify the actual SPI and shared architecture contract:

- implement both current `deserialize` overloads: the `Class<T>` overload for class targets and the `TypeRef<T>` overload for class and parameterized targets;
- convert `TypeRef.type()` to Jackson's complete `JavaType` / `JavaType`-backed `ObjectReader`; preserve nested generic arguments and do not fall back to a raw collection type;
- ensure the typed overload handles `TypeRef.of(Class<T>)` identically to the class overload;
- decide and test the Jackson behavior for JSON literal `null`, malformed JSON, unsupported `Type` forms, and parameterized maps/lists;
- confirm how canonical serialization is provided (public `CanonicalJson` tool, including whether Jackson can delegate a JSON value tree to it);
- confirm whether Jackson should accept externally supplied `ObjectMapper` configuration or expose a no-arg provider only.

The `byte[]` overloads and explicit strict-serialization mode described in [event-content-typing.md](./event-content-typing.md#jsoncodec-contract-model-decoding-ordered-maps-for-event-contents) are not part of the current `JsonCodec` SPI. Do not add codec-only overloads that are absent from the interface; treat those as coordinated future SPI work. Do not silently alter core or architecture decisions to resolve remaining contract gaps.

### 2. Provider implementation

Create:

- `matrix-json-jackson2/src/main/java/io/github/fherbreteau/matrix_client/jackson2/Jackson2JsonCodec.java`
- `matrix-json-jackson2/src/main/resources/META-INF/services/io.github.fherbreteau.matrix_client.core.codec.JsonCodec`

Implement `JsonCodec` using Jackson 2 `ObjectMapper`/`JsonFactory`. Provide a public no-argument constructor for `ServiceLoader`; optionally provide a constructor that accepts an `ObjectMapper` if configuration injection is part of the settled public design. Keep mapper configuration complete before publication and avoid mutable per-call configuration. An implementation shared across clients must be thread-safe.

Register Jackson modules only when they are available in the declared dependency set and needed for the specified Java types. Prefer small custom serializers/deserializers or `SimpleModule` registrations over dependencies that change model annotations. Do not upgrade Jackson versions or introduce unrelated dependency changes.

### 3. Configure deserialization behavior

Configure one immutable mapper for the agreed behavior:

- record support under the Java 21 baseline;
- `PropertyNamingStrategies.SNAKE_CASE` as a baseline only if it does not incorrectly rewrite model-defined JSON names; add explicit mix-ins or module-level property resolution for exceptions without editing model source;
- unknown-property tolerance for response compatibility;
- insertion-ordered parsing and `LinkedHashMap` materialization for `Map` targets and nested JSON objects;
- predictable `Number` representations accepted by core conversion (Jackson may use `Integer`, `Long`, `BigInteger`, `Double`, or `BigDecimal` as appropriate, but the codec's own repeated decode must be deterministic);
- conversion of SDK identifier records from JSON strings using constructors/factories, and serialization back to their exact string representation;
- `URI`, Java time, enums, arrays, generic nested `Map` and `List` behavior;
- preservation of explicit JSON `null` versus an absent component where the model represents that distinction.

For a property captured by `otherProperties`, consume unmatched JSON fields into the map and flatten them at serialization. Avoid duplicating unknown keys in both the ordinary unknown-field handler and the map. Define collision behavior if an `otherProperties` key duplicates a declared component; reject or apply one deterministic policy consistent with the shared codec contract, never emit duplicate JSON keys.

Handle records with non-snake-case or otherwise exceptional wire names through a central, documented mapping mechanism. Inspect all model record components and tests before selecting the mechanism; do not hardcode a partial list based on examples alone.

### 4. Canonical serialization

`serialize` must produce exactly one compact JSON representation, independent of ObjectMapper defaults:

- convert models to a library-neutral JSON value tree preserving typed content and `otherProperties` flattening;
- send the tree to the shared Canonical JSON writer in `matrix-core` if present and appropriate;
- ensure object keys are sorted by Unicode code point, not merely UTF-16 `String#compareTo` if that differs;
- use exact required string escaping, no insignificant whitespace, and UTF-8 for byte output;
- ensure integer/range, float, exponent and negative-zero handling follows the strictness signal from the API call, not an inferred Java type or endpoint heuristic;
- retain ordinary floating-point support where the Matrix model/spec permits values such as tag ordering;
- fail with `CodecMatrixException.serializationException(...)` for unsupported values or canonical writer failures, preserving the cause.

Do not emit Jackson pretty-printing, type metadata, class names, or Java implementation details. Ensure `String` and `byte[]` values are handled per the SPI contract, not serialized as quoted JSON strings when the contract means raw UTF-8 JSON input/output.

### 5. Error handling

Map malformed JSON, incompatible target types, invalid identifier construction, and Jackson mapping failures to `CodecMatrixException.deserializationException(...)`, preserving the root cause. Map serialization/canonicalization failures to `CodecMatrixException.serializationException(...)`.

Do not catch fatal JVM errors. Do not convert transport or Matrix response errors into codec exceptions. Avoid including full request/response JSON in exception messages because bodies can contain credentials or private messages.

The current `CodecMatrixException` can represent generic serialization/deserialization failures but the current `JsonCodec` SPI cannot convey strict canonical context. Implementing that distinction remains a coordinated `matrix-core` SPI/utility task; do not add a Jackson-only mode.

### 6. Service registration and Maven module

Keep the implementation in the already registered `matrix-json-jackson2` module. Preserve its existing dependency shape:

- `matrix-core` and `matrix-model`;
- Jackson 2 `jackson-databind` only as the third-party implementation dependency;
- existing JUnit Jupiter and AssertJ test dependencies.

Add no Jackson 3, Gson, JSON-B, or HTTP dependency. Register exactly one `JsonCodec` provider through the service file, with a public no-argument constructor. Verify the packaged jar contains the provider entry and that `MatrixClientFactory` discovers exactly one codec when only this codec is on the classpath.

## Tests

Add tests under `matrix-json-jackson2/src/test/java/io/github/fherbreteau/matrix_client/jackson2`.

Use representative, existing model types plus targeted fixtures where needed; do not create a duplicate model hierarchy. Cover:

### Deserialization

- ordinary records with required and optional fields;
- snake_case properties, exceptional camelCase JSON names, and nested records;
- SDK identifier values from JSON strings, including invalid identifier input;
- arrays, the `Class<T>` overload, `TypeRef.of(Class<T>)`, parameterized lists/maps, nested parameterized containers, nested ordered maps, and JSON scalar/null values;
- direct typed decoding of `List<Record>`, `Map<String, Record>`, and nested generic models, with assertions on the decoded element/value classes (not just raw collection types);
- closed enums, unknown extra response fields, and open string values;
- `otherProperties` capture and preservation;
- redacted/partial event records, with event `content` represented as raw ordered maps;
- deterministic map iteration order across repeated decodes;
- target `Map.class` and `List.class` use by existing `matrix-core` call sites;
- `URI`, `Instant`, and `Duration` fields used by models;
- JSON literal `null` and empty/malformed payload behavior as specified.

### Serialization

- record components serialized using exact Matrix wire keys;
- identifier wrappers serialized as strings;
- `otherProperties` flattened, with deterministic handling of collisions;
- maps/lists, nested values, nulls, booleans, strings and all supported number classes;
- canonical examples from the Matrix specification, including Unicode key ordering and string escaping;
- allowed float values in non-strict bodies and rejection behavior when strict canonical mode applies;
- serialize `String` and UTF-8 `byte[]` according to their intended JSON-value semantics; add byte-input/output method tests only if those overloads have landed in `JsonCodec` before implementation;
- stable output across repeated serialization and absence of whitespace/type metadata.

### Failures and service loading

- malformed JSON, incompatible field types, invalid identifiers, and non-serializable values produce the appropriate `CodecMatrixException` with a cause;
- no body contents appear in exception messages;
- `ServiceLoader.load(JsonCodec.class)` finds this provider;
- the `TypeRef<T>` overload resolves nested generic types and parameterized record collections without erasure;
- class targets work through both `deserialize(json, SomeClass.class)` and `deserialize(json, TypeRef.of(SomeClass.class))`;
- unsupported reflective `Type` inputs fail deterministically and are wrapped according to the codec error contract;
- multiple providers are left for factory selection logic rather than hidden by this implementation;
- no Jackson annotations are introduced into `matrix-model` or dependencies added to `matrix-core`/`matrix-model`.

Prefer the existing `matrix-tck` contracts for behavior that must be shared by Jackson 2, Jackson 3, Gson, and JSON-B. Keep module unit tests focused on Jackson-specific mapping mechanics and provider registration.

## Validation

Use the repository's Java 21 toolchain and run formatting, module tests, TCK where available, and module verification:

```bash
./mvnw -DspotlessFiles=matrix-json-jackson2 spotless:apply
./mvnw -pl matrix-json-jackson2 -am test
./mvnw -pl matrix-tck -am test
./mvnw -pl matrix-json-jackson2 -am verify
```

For focused tests:

```bash
./mvnw -pl matrix-json-jackson2 test -Dtest=Jackson2JsonCodecTest
```

If `matrix-tck` is not yet wired to this implementation, report that limitation; do not claim cross-codec conformance based only on Jackson unit tests.

Implementation status: the Jackson 2 provider in `matrix-json-jackson2`, its service registration, generic `TypeRef<T>` decoding, shared `ModelJsonMapper` usage, and focused tests are present. Jackson 3, Gson, and JSON-B providers are also implemented; shared codec TCK coverage exists for the implemented providers. This does not claim full cross-codec model parity or complete event-content behavior; see [event-content-typing.md](./event-content-typing.md). Endpoint-specific strict Canonical JSON behavior and remaining quality-gate work are tracked separately. `MatrixClientFactory` discovery with only this provider should be checked in an integration-level classpath test.
