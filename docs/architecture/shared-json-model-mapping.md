# Shared JSON model mapping across codec providers

Status: **implemented for all four providers (Jackson 2/3, Gson, JSON-B); behavioral parity enforced by the shared codec TCK**
Scope: `matrix-core` model-to-neutral-JSON mapping shared by all four codec providers

## Context

Jackson 2 and Jackson 3 use different library APIs (`com.fasterxml.jackson.*` and `tools.jackson.*`), but both providers must apply the same Matrix model conventions: Java-record component names map to Matrix wire names, `otherProperties` is flattened when serializing and captures unknown keys when deserializing, SDK identifier records serialize as scalar strings, and JSON tree values preserve insertion order and compatible scalar values.

Initially, these rules were implemented separately in both Jackson providers. The duplication created maintenance risk: a wire-name exception or record behavior could be fixed in one provider and missed in the other. It also caused SonarCloud to report a high duplicated-lines density on PR #29, despite the providers needing distinct Jackson 2 and Jackson 3 tree handling.

## Decision proposed

Keep Jackson-specific parsing and tree APIs inside each provider. Move only provider-independent conversion of SDK model values to and from a neutral JSON-compatible Java tree into `matrix-core` as `ModelJsonMapper`.

The neutral tree consists of `null`, `String`, `Boolean`, `Number`, insertion-ordered `Map<String, Object>`, and `List<Object>`. `ModelJsonMapper` has no Jackson, Gson, JSON-B, reflection-library, or other third-party dependencies. Each codec remains responsible for:

- parsing its native JSON tree;
- converting native tree nodes to neutral tree values while preserving insertion order and numeric semantics;
- converting classes with no shared conversion rule using its native library, where it supports that;
- translating any mapping or parsing failures into `CodecMatrixException`.

The shared mapper is responsible for:

- converting SDK identifiers, enums, temporal values, arrays, collections, maps, and records to neutral tree values;
- encoding closed protocol enums through the explicit `ProtocolEnumValue.wireValue()` contract, never through `toString()` or constant-name transformations;
- applying the common camelCase-to-wire-name convention and the explicit Matrix wire-name exceptions;
- flattening `otherProperties` and `other` record components into the containing JSON object;
- converting neutral maps into SDK records through a provider-supplied fallback for scalar and provider-specific values;
- recursively converting neutral JSON values into parameterized collections, maps, arrays, and nested records, leaving provider-specific scalar conversion to the fallback;
- parsing duration strings as either millisecond counts or ISO-8601 durations consistently across providers;
- applying shared exact-integer validation for bounded integer targets;
- assigning unknown keys to `otherProperties`/`other` where the record exposes such a component;
- converting map keys that are strings, SDK identifiers, `KeyId`s or enums with a wire value, and rejecting any other key type;
- converting unsigned (`Key`) and signed (`SignedKey`) one-time keys;
- writing an `UnknownEventContent` as its raw content. It therefore cannot be decoded from its own JSON, which holds no event type.

This is a common SDK mapping utility, not a codec SPI and not an extension point for arbitrary Jackson-specific configuration. Keep it in `matrix-core` only while it can remain dependency-free and consistent with the core/model dependency rules.

## Behavior and compatibility requirements

- Preserve existing JSON wire names, model property handling, null behavior, and extra-property collision policy.
- Preserve insertion order while materializing neutral maps and lists. The canonical writer may later sort keys for serialization; that is a separate serialization concern.
- Preserve JSON number values without lossy coercion before the provider-specific conversion or canonical writer handles them.
- Preserve support for model classes and custom records accepted by both providers; do not restrict conversion to a hard-coded set of SDK record classes.
- Keep `JsonCodec`, `matrix-model`, and provider dependencies unchanged by this mapping refactor. `ModelJsonMapper` is a public core utility for cross-module use and therefore needs complete Javadoc and focused tests.
- Do not silently change behavior for malformed values. Provider wrappers remain responsible for surfacing conversion failures with the established `CodecMatrixException` behavior.

### API compatibility

`ModelJsonMapper` is additive to `matrix-core`; existing `JsonCodec` providers and callers need not adopt it immediately. There is no change to model serialization shape or the codec SPI. Because the helper is public for use by implementation modules, treat future signature changes as API changes and keep the neutral tree/JDK-only contract narrow. No `matrix-model` annotations or third-party dependencies are introduced.

## Adoption order

1. Add `ModelJsonMapper` to `matrix-core` with focused tests for wire names, identifier/scalar handling, records, arrays/collections/maps, unknown properties and flattened extras. **Implemented in PR #29.** Superseded for parsing results: typed conversion now happens on the neutral tree in `AbstractNeutralJsonCodec`.
2. Refactor Jackson 2 and Jackson 3 to use the shared model-to-neutral-tree conversion and wire-name mapping; leave native parsing, tree traversal, scalar conversion, and provider error wrapping local. **Implemented in PR #29.** Superseded for parsing results: typed conversion now happens on the neutral tree in `AbstractNeutralJsonCodec`.
3. Run Jackson 2 and Jackson 3 module verification, the shared codec TCK, and the core tests. Compare representative inputs/outputs against the pre-refactor provider behavior. **Local verification passed:** `./mvnw -pl matrix-json-jackson3 -am verify`, `./mvnw -pl matrix-tck -am test`, and `./mvnw -pl matrix-json-jackson2 -am verify`.
4. Keep the shared recursive conversion limited to neutral values and JDK types. Providers must still own native tree traversal, parsing, numeric node interpretation, and serialization. Add tests for type validation and nested generic conversion in `matrix-core`, and provider integration tests for native-node-to-neutral-tree adapters.
5. Re-run the PR Sonar analysis. The target is to remove Jackson2/Jackson3 clone blocks without excluding files or suppressing duplication rules; other quality-gate conditions must continue to pass. **Still open:** PR #29 previously measured new-code coverage at 83.4%, while duplicate-line density remained 10.2% (threshold below 3%). The shared conversion refactor has not yet been validated against the updated quality gate.
5. After #29 lands, consider separate follow-up PRs for Gson and JSON-B to adopt the utility. Their providers should not change merely because the helper exists; adoption must be covered by each provider's own tests and TCK and must preserve each library's current behavior.

## Gson and JSON-B adoption status

PR #29 changed `matrix-core`, Jackson 2, and Jackson 3. **Gson and JSON-B now also use `ModelJsonMapper`** for wire-name mapping, model-to-neutral-tree serialization, and neutral-tree-to-model conversion (record mapping, parameterized collections/maps/records, identifier records, extra-property capture, exact-integer and Boolean validation), while retaining their native parsing and tree traversal. All four extend `AbstractNeutralJsonCodec` in `matrix-core`, which implements the `JsonCodec` overloads and binds the neutral tree to Java types; Gson and Jackson additionally bind otherwise unsupported classes with their own reflection. The shared codec TCK (`matrix-tck`) is authoritative for the observable parity contract: identifier scalar serialization, exceptional wire names with extras, nested parameterized records, boxed/primitive Boolean null semantics, exact enum wire tokens, JSON null preservation in collections, and recursively immutable ordered raw JSON trees. All four providers pass the extended contract.

## Collection immutability ownership

Parser containers are temporary: Gson/JSON-B parsing preserves JSON nulls and insertion order in mutable temporaries, and `ModelJsonMapper.toNeutralJsonValue` exposes raw trees as recursively immutable ordered maps/lists. Immutability of recognized model collections is owned by the model layer: `matrix-model` records (including SDK and add-on `EventContent` implementations) defensively copy collection components through `ModelValues.immutableValue` in their compact constructors, and `ModelJsonMapper.fromJsonRecord` applies the same recursive copy at the conversion boundary. `Collections.unmodifiable*` wrappers preserve null elements and `LinkedHashMap`/`LinkedHashSet` iteration order; `List.copyOf`/`Map.copyOf` are not used for this because they reject nulls.

## Enum wire-value contract and v1.19 audit

Every protocol enum in `matrix-model` implements `ProtocolEnumValue`, whose `wireValue()` returns the exact Matrix protocol token. Codecs serialize and deserialize enums exclusively through `wireValue()`; `toString()` and `name()` are never used for wire encoding. The only enum that does not implement the contract is `events.EventFormat`, which is an SDK-internal serialization choice with no Matrix protocol counterpart.

All 24 protocol enums were audited against the Matrix v1.19 specification (`specs/matrix-spec-1.19/data/`). Every `wireValue()` matches the token defined by the specification: `Membership` (`invite`/`join`/`leave`/`ban`/`knock`), `Direction` (`b`/`f`), `Presence` (`offline`/`online`/`unavailable`), `JoinRules` (`public`/`knock`/`invite`/`private`/`restricted`/`knock_restricted`), `HistoryVisibility` (`invited`/`joined`/`shared`/`world_readable`), `GuestAccess` (`can_join`/`forbidden`), `Preset` (`private_chat`/`trusted_private_chat`/`public_chat`), `Visibility` (`public`/`private`), `KeyAlgorithm` (`ed25519`/`curve25519`/`signed_curve25519`), `RoomKeyAlgorithm` and `RoomEncryptionAlgorithm` (`m.megolm.v1.aes-sha2`), `KeyBackupAlgorithm` (`m.megolm_backup.v1.curve25519-aes-sha2`), `CrossSigningKeyUsage` (`master`/`self_signing`/`user_signing`), `PushFormat` (`event_id_only`), `ThirdPartyMedium` (`email`/`msisdn`), `IdServerUnbindResult` (`success`/`no-support`), `ShortAuthenticationString` (`decimal`/`emoji`), `RequestAction` (`request`/`request_cancellation`), `CallHangup` reasons, `Filter` event fields and search categories, `ImagePack` usage, and `JoinRules.AllowConditionType` (`m.room_membership`).

Compatibility implications: changing a `wireValue()` is a wire-visible behavior change and requires an explicit compatibility review and release note. Adding a constant for a newer specification version is source- and binary-compatible for callers that do not switch exhaustively, but decoding a value the SDK does not know still fails (closed-set rule, see [server-version-compatibility.md](server-version-compatibility.md#5-unknown-values-closed-sets-follow-the-specification-open-sets-are-logged)).

## Out of scope

- Moving Jackson `JsonNode` parsing or native numeric coercion into `matrix-core`.
- Introducing Jackson 2 as a dependency of Jackson 3, or vice versa.
- Adding Jackson/Gson/JSON-B APIs or annotations to `matrix-model`.
- Replacing `CanonicalJsonWriter` or the `JsonSerializationMode` contract.
- Claiming Gson/JSON-B adoption until their implementation and tests actually use `ModelJsonMapper` (now satisfied: both providers delegate to it and the shared TCK verifies parity).

## Validation

For the Jackson change series, run:

```bash
./mvnw -pl matrix-json-jackson3 -am verify
./mvnw -pl matrix-tck -am test
./mvnw -pl matrix-json-jackson2 -am verify
```

The implementation is complete for all four providers when these checks pass and the PR quality gate confirms the duplication density is below its configured threshold.

## Scalar and container targets

- A number is read as milliseconds since the Unix epoch only for an `Instant` record component, including in the containers of that component. A standalone `Instant` target, alone or in a collection, accepts only an ISO-8601 string.
- Serialization mirrors this rule: an `Instant` inside a record is written as epoch milliseconds, a standalone one as an ISO-8601 string.
- An enum that does not implement `ProtocolEnumValue` is rejected when serializing and decoding; `toString()` is never a wire value. This includes add-on enums.
- Integral conversion checks the number of digits before expanding a number, so a huge exponent is rejected at once. Integers of more than 10,000 digits are not supported.
- Generic arrays are built with the requested component type. The only collection and map classes accepted are `List`, `Set`, `Collection`, `Iterable` and `Map`; an implementation class such as `HashMap` is rejected.

## Namespaced `m.` keys

`ModelJsonMapper.wireName` gives the JSON name of a record component for writing, reading and extra-property capture. In records of the SDK model only:

- a component named `m` followed by an upper case letter stands for an `m.` key (`mRelatesTo` is `m.relates_to`);
- the components of the server capabilities and of the room summary, which lack the prefix, are listed per record type;
- an `m.` key has no other spelling on reading;
- an empty `m.new_content` is omitted when writing.

Records defined by applications keep the plain camel case to snake case conversion.

## Unions

Sealed types that are not JSON objects with the record components have their own wire form:

| Value | Written and read as |
|---|---|
| `PushValue`, `CallVersion`, `IdentityServer.BaseUrl` | the string, integer, boolean or `null` they hold |
| `PushAction.Notify` | `"notify"` |
| `PushAction.SetTweak` | `{"set_tweak": …, "value": …}`, without `value` when unset |

`dont_notify` and `coalesce` are removed from the action arrays that are read. Any other unknown action fails to decode: the specification defines no handling for it, so the set is treated as closed.

## Unset components

Homeservers reject some fields sent as `null`, so an unset component is not written:

| Value | Written |
|---|---|
| `null` component of an SDK record (`matrix-model`, `core.internal.model`), at any depth | omitted |
| `SetPusherRequest.kind` (a `null` kind deletes the pusher) | `null` |
| `IdentityServer.BaseUrl.NoIdentityServer`, `PushValue.NullValue` | `null` |
| map entry (raw event content, `otherProperties`) or list element | `null` |
| `null` component of a record defined by an application | `null` |

A component that the specification requires even when `null` must be added to `REQUIRED_NULLABLE_COMPONENTS` in `ModelJsonMapper`.

## Decision: no direct typed decoding

Decoding binds the neutral tree to the model; no provider decodes straight into the typed result.

**Why:** the model conventions (wire names, extra properties, field normalization, sealed types, explicit JSON `null`, raw ordered event content) are applied once, on the neutral tree, in `matrix-core`. A direct path would have to reimplement them with the extension points of four libraries, and no such path preserving the same semantics exists today.

**Measured cost:** for a synthetic `/sync` response of 9.1 million characters (50 rooms of 1,000 `m.room.message` events), decoded with Jackson 2 on JDK 25, the heap retained by each representation, measured separately after garbage collection, was 48 MB for the Jackson tree, 42 MB for a map/list tree equivalent to the neutral tree and 31 MB for the typed `SyncResponse`. These are not additive peak figures, since the representations share strings.

**Open option:** building the neutral tree directly from each provider's streaming parser would remove the intermediate provider tree without changing the binding.

