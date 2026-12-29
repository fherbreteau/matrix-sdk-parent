# Core JSON canonicalization and serialization context

Status: implemented in `matrix-core` and the four codecs (Jackson 2/3, Gson, JSON-B), exercised by the shared codec TCK. The rest of this document is the plan as written before the implementation.
Target module: `matrix-core`

## Context at the time of the plan

`matrix-http-jdk` and `matrix-json-jackson2` now contain first implementations, and `JsonCodec` has a generic `TypeRef<T>` deserialization overload. The accepted event-content architecture requires the JSON providers to produce Canonical JSON for request bodies, but the current `matrix-core` API only exposes `JsonCodec#serialize(T)`. It cannot tell a codec whether values are subject to strict Canonical JSON value restrictions.

Until that shared core contract exists, Jackson 2 can provide compact deterministic JSON and finite decimal values, but cannot enforce “reject fractions/range overflow only for event contents and signed objects” without breaking ordinary bodies that allow fractions. Adding Jackson-specific methods would create inconsistent provider behavior. Therefore the next module task should be the dependency-free core contract and utility, before implementing Jackson 3, Gson, or JSON-B.

This task is a prerequisite, not a claim that the accepted design is already fulfilled. The separate accepted decisions remain in [event-content-typing.md](./event-content-typing.md#serialization-matrix-canonical-json).

## Goal

Implement in `matrix-core`:

1. a public, dependency-free Canonical JSON writer over the agreed JSON value tree (`Map`, `List`, `String`, `Number`, `Boolean`, and `null`);
2. a public serialization context/mode in `JsonCodec` that distinguishes ordinary request-body serialization from strict Canonical JSON value validation;
3. tests and TCK-ready contracts that every codec can use identically.

No Jackson, Gson, JSON-B, HTTP client, or other third-party types may appear in this core API. Preserve the existing minimal dependency rule.

## Proposed public API direction

The exact naming can be settled during implementation, but keep these semantics:

```java
public enum JsonSerializationMode {
    REQUEST,
    CANONICAL_JSON
}
```

`REQUEST` means canonical *form* (UTF-8, compact, Unicode-code-point key ordering) while allowing finite fractional values where the endpoint model permits them. `CANONICAL_JSON` additionally enforces the Matrix Canonical JSON value rules: integers only, no negative zero, and integer range `[-(2**53)+1, (2**53)-1]`.

Add a new overload to `JsonCodec` that is backward compatible for existing providers, such as:

```java
<T> String serialize(T value, JsonSerializationMode mode);
```

Its default behavior must be considered carefully: it may safely delegate `REQUEST` to the existing `serialize(T)` implementation, but it must not silently claim strict validation for a provider that does not implement the new mode. For strict mode, the default should fail explicitly (or use the public core utility only if conversion into the neutral JSON tree is part of a shared SPI contract). Do not provide a default that erases the requested semantics.

Keep `serialize(T)` for existing source and binary compatibility. It should have a clearly documented meaning consistent with ordinary request bodies and remain the default path used by existing code.

## Implementation scope

### 1. Canonical JSON writer

Add the writer in a public package of `matrix-core`, not `internal`, because separate codec modules must use it. The implementation should:

- recursively write only the supported neutral JSON values;
- sort object keys by Unicode code point, not Java UTF-16 code-unit order;
- emit compact JSON with no insignificant whitespace;
- use the shortest UTF-8-compatible string representation and escape only characters required by JSON;
- emit finite fractional values in `REQUEST` mode using a specified deterministic shortest representation;
- reject non-finite numbers in every mode;
- in strict mode, reject fractional values, negative zero, and integers outside the exact IEEE-754 range specified by Matrix;
- handle `Integer`, `Long`, `BigInteger`, `BigDecimal`, `Double`, `Float`, and other `Number` subclasses without silent truncation or loss of precision;
- reject unsupported object types and non-string map keys with `CodecMatrixException.serializationException(...)` (or the final exception API agreed in [exceptions.md](./exceptions.md));
- avoid mutating caller-supplied maps/lists.

The JSON tree conversion from records, identifiers, enums, and `otherProperties` remains the codec’s responsibility. The utility must not use reflection to inspect model classes.

### 2. `JsonCodec` serialization mode

Extend `JsonCodec` with the mode overload while retaining existing methods. Document:

- when `serialize(T)` is used;
- what each mode guarantees;
- whether each mode returns a Java `String` representing UTF-8 JSON text;
- how null input and exceptions behave;
- how third-party providers that have not implemented strict mode fail explicitly.

The core change must answer the public API compatibility questions:

1. **Existing code:** existing `serialize(T)` call sites continue to compile and preserve their intended ordinary-body behavior.
2. **Serialization:** strict-mode selection is explicit and deterministic; default serialization does not unexpectedly reject valid float-bearing bodies.
3. **Binary compatibility:** prefer a default interface method to avoid invalidating existing provider binaries; strict mode must nevertheless fail explicitly for providers without implementation.
4. **Extension:** this is a shared SPI contract used by all codec modules, not a Jackson-only extension.

Update the Jackson 2 implementation in the same change series to use the core utility and implement strict mode. Keep all other codecs out of scope until the common contract and TCK exist, but do not begin those modules before this API is settled.

### 3. Core call-site classification

Before switching core calls to strict mode, classify every serialization call as either:

- ordinary request body; or
- strict event/signed-object value.

Only the contexts listed by [event-content-typing.md](./event-content-typing.md#serialization-matrix-canonical-json) should request strict value checks: room event/state content, `createRoom` fields subject to the event rules, and signed objects such as device/cross-signing keys and key-backup `auth_data`. Other bodies use ordinary request mode, which permits finite floats where the specification allows them (for example `m.tag.order`).

Do not infer strictness from the Java class name: custom event contents and map payloads are supported. The calling core operation must supply the mode explicitly.

### 4. Tests

Add core unit tests for:

- canonical examples from the v1.19 specification;
- Unicode code-point key sorting, including supplementary characters;
- exact string escaping and compact output;
- every accepted `Number` subtype, including integral-valued float instances, decimals, exponent-scale `BigDecimal`, negative zero, non-finite values, and range boundaries;
- strict versus request mode behavior;
- unsupported values, map-key validation, and non-mutation of input collections;
- thread-safe concurrent calls to the immutable writer if its API is stateful or shared.

Add or extend `matrix-tck` cases for both serialization modes and every codec implementation. The TCK should verify identical bytes for equivalent trees and explicit strict-mode refusal. Until those codec providers exist, note which implementations are not yet exercised.

Add focused Jackson 2 tests proving its record/map-to-neutral-tree conversion delegates to the core writer and chooses mode only from the caller context.

## Validation and completion criteria

Run formatting and targeted/full checks:

```bash
./mvnw -DspotlessFiles=matrix-core,matrix-json-jackson2 spotless:apply
./mvnw -pl matrix-core -am test
./mvnw -pl matrix-json-jackson2 -am verify
./mvnw -pl matrix-tck -am test
```

This step is complete only when:

- `matrix-core` and `matrix-model` remain free of third-party dependencies;
- existing `serialize(T)` providers remain source/binary compatible through the selected default-method behavior;
- strict mode cannot silently pass through an unvalidated legacy provider;
- `matrix-core` uses strict mode only at the classified call sites;
- Jackson 2 tests pass and the module meets its coverage threshold;
- TCK tests encode the common contract, with unsupported/unimplemented codec modules clearly identified;
- the full reactor `verify` passes.

## Follow-on order

After this core contract is implemented, the recommended sequence is:

1. complete Jackson 2 canonical writer integration and its TCK implementation;
2. implement the next codec provider only after shared TCK cases exist;
3. implement the remaining codec providers against the same contract;
4. separately plan the accepted event type registry/mapper completion, room-version checks, server-version handling, exception design, and application-service mode.
