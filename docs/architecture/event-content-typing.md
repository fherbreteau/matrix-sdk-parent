# Typing of event contents

How the SDK turns the `content` of an event into a model class, depending on the event `type`.

Status: **accepted, partially implemented** (option B', raw representation, type registry, `JsonCodec` contract, `EventMapper` signature and access, Canonical JSON serialization, redacted events, see [Decisions](#decisions)). The raw event-content records and mapper implementation exist. The `JsonCodec` SPI supports typed generic decoding through `TypeRef<T>`, UTF-8 byte-oriented decoding and serialization, and request versus strict Canonical JSON serialization modes. `matrix-core` provides the dependency-free Canonical JSON writer and raw-map-to-model converter; the Jackson 2 provider uses the shared writer and supports the SPI's mode-aware serialization contract. `EventMapper` is available from `MatrixClient` and the SDK event type registry is populated through `ServiceLoader`. Jackson 3, Gson and JSON-B providers now use the shared writer and the codec TCK exercises all four providers. Raw event trees and `UnknownEventContent` are now recursively immutable while preserving map order and JSON nulls, and the `m.secret_storage.key.<key ID>` prefix types are mapped to `SecretStorageKeyDescription`. The shared codec TCK now covers ordered raw maps, null preservation, raw-tree immutability, wire-name and extra-property behavior, and event conversion outcomes across all four providers. All four providers (Jackson 2/3, Gson, JSON-B) now use `ModelJsonMapper` for shared model conventions, and large `/sync` fixture performance checks are part of the shared TCK. All four providers exhibit the same observable model-conversion behavior: identifier records serialize as JSON scalars, exceptional wire names and extra-property capture follow the shared contract, closed enums decode only their exact wire tokens, boxed `Boolean` accepts JSON `null` while primitive `boolean` rejects it, and strings/numbers are rejected for Boolean targets. Recognized model records (including SDK and add-on `EventContent`) defensively copy their collection components into recursively immutable, insertion-ordered, null-preserving collections at construction; raw JSON trees and `UnknownEventContent` are exposed the same way. Remaining work: Sonar duplication/coverage gate validation.

Sources: [Types of room events](https://spec.matrix.org/v1.19/client-server-api/#types-of-room-events), [Room event format](https://spec.matrix.org/v1.19/client-server-api/#room-event-format), [Redactions](https://spec.matrix.org/v1.19/client-server-api/#redactions), [`GET /_matrix/client/v3/sync`](https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv3sync).

## The problem

In Matrix, the structure of the `content` object of an event depends on the `type` field, which is a **sibling** of `content`, not a field inside it:

```json
{
  "type": "m.room.member",
  "state_key": "@alice:example.org",
  "content": { "membership": "join", "displayname": "Alice" }
}
```

To build a `Member` record from this `content`, the decoder must read `type` first, find the class that matches it, then decode `content` into that class.

## Current design

Certain, from the code:

- Event records keep raw event content in `Map<String, Object>` values; typed conversion is requested through `Event#content(EventMapper)`.
- `EventMapper` links an event type to a content class and converts the event's raw content on demand. The `content(EventMapper)` method of each event record delegates to the mapper.
- `matrix-core` implements `EventMapper` by converting raw content through `RawEventContentConverter`; invalid known content is returned as `UnknownEventContent` and non-empty failures are logged.
- `JsonCodec` supports `deserialize(String, Class<T>)`, typed `deserialize(String, TypeRef<T>)`, corresponding UTF-8 `byte[]` deserialization methods, and serialization to `String` or UTF-8 `byte[]` in request or strict mode. The shared writer and serialization mode are implemented.

### Why it does not work as it is

The earlier design problem is resolved by keeping event content raw and converting only when requested:

- Generic codecs deserialize event content as ordered `Map<String, Object>` values, so they do not need to instantiate the `EventContent` interface.
- `event.content(mapper)` asks the mapper to look up the event type and convert the raw content to its registered model class.
- The application can then use `instanceof` and pattern matching on the returned `EventContent`; unknown types and content that fails conversion are represented as `UnknownEventContent`.

## Constraints

| Constraint | Origin |
|---|---|
| No serialization annotation in `matrix-model`, no dependency in `matrix-model` and `matrix-core` | [`ai-review.md`](../../ai-review.md) |
| Every JSON codec module (Jackson 2, Jackson 3, Gson, JSON-B) must give the same result | TCK (`matrix-tck`) |
| Custom event types are allowed by the specification (for example `com.example.game.score`) and must be usable by applications | [Types of room events](https://spec.matrix.org/v1.19/client-server-api/#types-of-room-events) |
| An unknown type or value must never make decoding fail: it is kept as a raw value and logged | [server-version-compatibility.md](server-version-compatibility.md#5-unknown-values-closed-sets-follow-the-specification-open-sets-are-logged), decision 5 |
| Add-on modules may bring their own event types | [extension-api.md](extension-api.md) |
| `/sync` responses can be large and frequent: decoding cost matters | [`ai-review.md`](../../ai-review.md), focus on performance |

## Cases handled by the design

| Case | Consequence |
|---|---|
| **Unknown type** (custom, newer than the SDK, or simply not modelled yet) | The content must be kept in a raw form (for example a `Map<String, Object>` or the JSON text), with its type. |
| **Redacted event** | The server removes every key of `content` not required by the protocol. A `m.room.message` arrives with an empty `content`. Decoding it into a record whose constructor checks required fields (`requireNonNull`) would fail. |
| **Encrypted event** (`m.room.encrypted`) | The content decoded from JSON is the encrypted payload. The real event, with its own type, only exists after decryption, which is out of scope of `matrix-core`. |
| **Same type, different shape depending on the room version** | For example `creator` in `m.room.create` exists in room versions 1 to 10 only. The record must accept both shapes. |
| **Events without room** (account data, presence, ephemeral, to-device) | Same problem, with other types (`m.direct`, `m.typing`, `m.receipt`…). |
| **Sending events** | The opposite direction: the SDK serializes a content object and must know its type. `EventContent#eventType()` already covers it. |

## Options

### A. Eager decoding in each codec, driven by a type registry

`matrix-core` defines a registry (type → content class), filled with the types of the SDK and extended through `ServiceLoader` by applications and add-on modules. Each codec module receives it and implements a custom deserializer for event objects: read `type`, look up the class, decode `content` into it, or into an `UnknownEventContent(type, raw)` when the type is unknown or decoding fails.

- The content is in its final class right after decoding, so `instanceof` and pattern matching work, and `EventMapper` disappears.
- The polymorphic logic is written **four times**, once per JSON library, each with its own extension API. The TCK must check that the four behave the same, including for redacted and unknown events.
- Every event of every `/sync` response is fully decoded, even if the application never reads it.

### B. Lazy decoding: raw content in the model, conversion on demand

The event records keep `content` in a raw, library-neutral form (for example `Map<String, Object>`, which all four libraries can produce without custom code). A `matrix-core` service converts it on demand into the class the caller asks for, for example `events.content(event, Member.class)`, using the codec.

- No polymorphic logic in the codecs: only a standard `Map` is needed. Unknown, custom and redacted events need no special handling until someone reads them.
- Only the events actually read are converted: good fit for large `/sync` responses.
- Each conversion goes through the codec (`Map` → JSON → record, or a new direct conversion method in `JsonCodec`), so reading the same content twice converts it twice unless the result is cached.
- The typed access needs a `matrix-core` object (the codec lives there), so it cannot be a plain accessor of a `matrix-model` record.

### B'. Lazy decoding through `EventMapper` (variant of B)

Same principle as B, but the conversion is done by `EventMapper`, which now looks up the class **and** converts the raw content. The interface stays in `matrix-model`; its implementation lives in `matrix-core`, which has the codec and the type registry.

```java
// matrix-model
public interface EventMapper {
    /** Known type: content converted to its model class. Unknown type: UnknownEventContent(type, raw content). */
    EventContent map(String type, Map<String, Object> content);
}

public record ClientEvent(Map<String, Object> content, /* ... */ String type /* ... */) {
    public EventContent content(EventMapper mapper) {
        return mapper.map(type, content);
    }
}

// application
if (event.content(mapper) instanceof Member member) {
    // ...
}
```

- Keeps all the advantages of B: simple codecs, unknown, custom and redacted events handled in one place, `/sync` only pays for what is read.
- Removes the main drawback of B: the typed access stays on the record (`event.content(mapper)`), not on a separate service.
- `Event#content(EventMapper)` returns `EventContent` for pattern matching, avoiding unchecked generic casts.
- `matrix-model` keeps no dependency: it only declares the interface. Tests of the model can use a hand-written mapper.

Implementation characteristics:

- **Mapper access** is through the client, see [Access to the mapper and caching](#access-to-the-mapper-and-caching).
- **Repeated conversions** are performed on every `content(mapper)` call; applications can retain the converted result when needed.
- **Redacted events** are not detected by the mapper; `ClientEvent.isRedacted()` is available, see [Redacted events](#redacted-events).
- **Thread safety**: event type registrations are completed while the mapper is being constructed, before it is exposed by the client. The registry is then read-only for event conversion.

### C. Two-phase decoding in `matrix-core`

The codec decodes events with a raw `content` (as in B), then `matrix-core` immediately converts each content using the type registry (as in A).

- The polymorphic logic is written **once**, in `matrix-core`, for all codecs.
- Every content is decoded twice (JSON → `Map` → record).
- Needs a conversion method in the `JsonCodec` SPI (`Map` → class), or a round trip through JSON text.

### D. Status quo: `EventMapper` and a cast

Rejected: it does not work with any generic codec, for the reasons given in [Why it does not work as it is](#why-it-does-not-work-as-it-is).

## Assessment

Option **B'** (lazy decoding through `EventMapper`) is chosen, see [Decisions](#option-b-lazy-decoding-through-eventmapper).

- Unknown, custom, redacted and encrypted events are handled in one place, the mapper.
- The codecs stay simple, which makes the TCK easier to satisfy.
- `/sync` only pays for what the application reads.
- The typed access stays on the event records, with pattern matching instead of an unchecked generic cast.

Option **C** was the alternative: it keeps the logic in one place, at the cost of decoding every content twice. The mapper does not cache conversions: an application that reads the same content several times keeps the result itself (see [Access to the mapper and caching](#access-to-the-mapper-and-caching)).

## Decisions

### Option B': lazy decoding through `EventMapper`

Option [B'](#b-lazy-decoding-through-eventmapper-variant-of-b) is confirmed. The event records keep their content raw, and `EventMapper`, implemented in `matrix-core`, converts it on demand.

### `EventMapper` signature: `map(String type, Map<String, Object> content)`

The mapper receives the event type and the raw content, not the whole event:

```java
EventContent map(String type, Map<String, Object> content);
```

- No interface shared by the five event records is needed.
- The mapper does not see `unsigned`, in particular `unsigned.redacted_because`. This constrains the handling of redacted events (question 5).

### Access to the mapper and caching

- **The client provides the mapper directly** through `client.eventMapper()`. `EventMapperImpl` populates its registry during construction; registration is not part of the public `EventMapper` interface.
- **The mapper does not cache its results.** Each call to `content(mapper)` converts the raw content again. Keeping the converted content, if needed, is the responsibility of the application that uses the SDK, avoiding SDK cache growth.

### `JsonCodec` contract: model decoding, ordered maps for event contents

- **The SPI keeps decoding into the model.** `deserialize(json, Class<T>)` stays: the codec decodes every response into its model record (`SyncResponse`, `LoginResponse`…), as today.
- **Event contents are the only special case.** Inside those records, the `content` of events and state events is decoded as a raw `Map<String, Object>`, whose values are nested `Map<String, Object>`, `List<Object>`, `String`, `Number`, `Boolean` or `null`. Only this `Map` → content class conversion is done by `matrix-core` (through the `EventMapper`). No conversion method is added to the SPI.
- **`String` and `byte[]`.** The SPI is extended to accept and produce both `String` and `byte[]` (UTF-8), so that a transport working on bytes does not need an extra conversion.
- **Order is preserved**: the iteration order of each map follows the order of the keys in the JSON text, at every level (for example a `LinkedHashMap`).
- **Determinism**: decoding the same JSON text twice with the same codec gives equal maps, with the same iteration order. `Map#equals` ignores the order, so the TCK must check both equality and iteration order.
- **No equality required across codecs.** Two codecs may produce different maps for the same JSON, in particular different `Number` subclasses. The `matrix-core` converter accepts any `Number`.
- **Extra keys (`otherProperties`).** A record with an `otherProperties` map receives the JSON keys that match none of its components, and the codec writes the entries of that map as keys of the JSON object, at the same level as the components. The map itself never appears as a key.
- **Records of `matrix-core`.** Bodies with a single scalar or list field are records of the `internal.model` package of `matrix-core`, not of `matrix-model`. The codecs decode and encode them like the model records. With JPMS, `matrix-core` must therefore open that package to the codec modules (`opens ... internal.model`), which is to settle with the future `module-info.java`.

Consequences, to take into account when implementing:

- **Each codec decodes the model records without annotations**: `snake_case` JSON names, records, open enumerations, unknown fields ignored ([server-version-compatibility.md](server-version-compatibility.md#5-unknown-values-closed-sets-follow-the-specification-open-sets-are-logged)), identifier types built from strings. The TCK must check that the four codecs behave the same on these points; unlike [option A](#a-eager-decoding-in-each-codec-driven-by-a-type-registry), no polymorphic decoding is needed.
- The `JsonCodec` SPI now includes UTF-8 `byte[]` variants alongside `String` methods, plus typed generic decoding and serialization-mode methods; codec providers must implement or inherit the documented behavior.

- **Serialization modes.** `REQUEST` mode writes the compact canonical form and permits finite fractional values; `CANONICAL_JSON` mode additionally enforces Canonical JSON's integer and range restrictions. `matrix-core` selects strict mode for room-event contents, create-room requests, and selected signed-object operations. Other endpoint request bodies use request mode.

### Serialization: Matrix Canonical JSON

Every serialized event is written as [Canonical JSON](https://spec.matrix.org/v1.19/appendices/#canonical-json): the shortest UTF-8 encoding, keys sorted by Unicode code point, no insignificant whitespace, integers only in `[-(2**53)+1, (2**53)-1]`, no exponent, no decimal part, no `-0`. This replaces the earlier "same JSON as parsed" round-trip rule. The value rules (integers only) are restricted to the bodies the specification subjects to them, see below.

- **One rule for implemented providers.** Jackson 2 serializes values through the shared writer, so output does not depend on the formatting of the received JSON. Cross-provider byte-for-byte equivalence remains unverified until the other codec providers and shared TCK exist.
- **What the specification requires.** Certain: Canonical JSON is the encoding used for signatures, and the one in which the 65536-byte [event size limit](https://spec.matrix.org/v1.19/client-server-api/#size-limits) is measured. From [room version 6](https://spec.matrix.org/v1.19/rooms/v6/#canonical-json), servers strictly enforce its value rules and answer `M_BAD_JSON` on `PUT /rooms/{roomId}/send/{eventType}/{txnId}` otherwise. The specification does not require clients to send the canonical *form* (key order, whitespace); sending it is always valid.
- **Event type.** The type of an outgoing content comes from `EventContent#eventType()`.

Decided details:

- **The codecs write request bodies and parse response bodies.** Each `JsonCodec` implementation is responsible for producing the canonical form when it serializes a request body.
- **`matrix-core` provides `CanonicalJsonWriter`**, a dependency-free writer over `Map`, `List`, `String`, `Number`, `Boolean` and `null`. Jackson 2 converts values to this tree with its library and uses the shared writer; `matrix-core` does not write request bodies itself.
- **Values Canonical JSON cannot represent** (floating-point numbers, integers out of range, `-0`) are refused **only where the specification applies the Canonical JSON value rules**: the contents that become room events (`PUT /rooms/{roomId}/send/…`, `PUT /rooms/{roomId}/state/…`, the `initial_state`, `creation_content` and `power_level_content_override` of `POST /createRoom`) and the signed objects (device keys, one-time and fallback keys, cross-signing keys, signatures, key backup `auth_data`). There, serialization fails with an `M_BAD_JSON` error, before anything is sent. This applies to the contents of the SDK and to custom contents alike: custom contents sent as room events must follow the Canonical JSON rules.
- **Other bodies accept floating-point numbers.** Account data, tags, to-device messages and the other request bodies are not subject to these value rules: the specification itself defines a float there (`order` of [`m.tag`](https://spec.matrix.org/v1.19/client-server-api/#mtag), also the body of `PUT /user/{userId}/rooms/{roomId}/tags/{tag}`). They are still written in the canonical form (key order, no whitespace), with floats in their shortest representation.
- **When decoding**, a value is accepted when it fits the type of its component: only components typed `Double` accept a floating-point number (today `Tag.TagInfo#order` only). A received content that holds a float, or an integer out of range, where its record expects an integer does not fit; the mapper returns it as an `UnknownEventContent` (type and raw content kept, logged as an unknown value, see [server-version-compatibility.md](server-version-compatibility.md#5-unknown-values-closed-sets-follow-the-specification-open-sets-are-logged)). The decoding of the response itself does not fail. Raw maps (`otherProperties`, `UnknownEventContent`) keep such values as decoded.
- **Scope of the canonical form: every request body**, not only event contents.

Consequences, to take into account when implementing:

- **`serialize` must know which rule applies.** Resolved: `JsonCodec` accepts `JsonSerializationMode.REQUEST` or `JsonSerializationMode.CANONICAL_JSON`; the latter applies the strict Canonical JSON value restrictions. `matrix-core` selects the mode for request bodies.
- **Events of room versions 1 to 5** may hold values Canonical JSON forbids (for example power levels written as floats, integers out of range: see the warning in the [Canonical JSON](https://spec.matrix.org/v1.19/appendices/#canonical-json) section). Such contents become `UnknownEventContent`, even for a type known to the SDK, and cannot be sent back unchanged. Power levels written as strings (room versions 1 to 9) are in the same case: see [Power levels of rooms older than version 10](#power-levels-of-rooms-older-than-version-10-not-supported).
- **Codec conformance tests remain incomplete.** There is no shared TCK yet. Canonical JSON writer tests in `matrix-core` cover Unicode code-point key order, escaping, and numeric constraints; provider-specific tests remain necessary as additional codecs are implemented.
- **Provider implementation status.** All four JSON providers use the shared writer; the TCK verifies their canonical output behavior.
- **The writer is public API.** `CanonicalJsonWriter` is in the exported `core.codec` package so codec modules can use it; it is part of the API surface considered by [extension-api.md](extension-api.md).
- **Local serialization failure.** `CanonicalJsonWriter` raises `CodecMatrixException` for values that violate strict Canonical JSON constraints. It does not send an `M_BAD_JSON` response; callers must treat this as a local serialization failure.
- **Key order at decoding is kept** ([`JsonCodec` contract](#jsoncodec-contract-model-decoding-ordered-maps-for-event-contents)), although the Canonical JSON output sorts the keys.

### Power levels of rooms older than version 10: not supported

The SDK does not support the non-integer power levels of rooms older than [room version 10](https://spec.matrix.org/v1.19/rooms/v10/#values-in-mroompower_levels-events-must-be-integers). This is a deliberate limitation, accepted by the project owner.

- **What the specification allows.** In room versions 1 to 9, the values of `m.room.power_levels` may be strings (`"50"`); in room versions 1 to 5, they may also be floating-point numbers, which Canonical JSON forbids from room version 6. Room version 10 requires integers.
- **What the SDK does.** `PowerLevels` only accepts integers. A content holding a string or a fractional value does not fit it: the mapper returns it as an `UnknownEventContent`, with its raw content kept and logged as a content that does not fit. No tolerant conversion (strings parsed, floats truncated) is done, and the SDK does not look at the room version.
- **Consequences for applications.** In such a room, the application has no typed power levels: it cannot use `PowerLevels` to check permissions, and must read the raw content of the `UnknownEventContent` itself if it needs them. Sending back the content unchanged is refused when it holds a float (`M_BAD_JSON`). Rooms of versions 1 to 9 whose power levels are written as integers, which is what current servers and clients produce, are not affected.
- **Why.** Room version 10 is the default room version recommended by the specification since v1.6 (then 11 since v1.14, 12 today: [Room versions](https://spec.matrix.org/v1.19/rooms/)); the remaining older rooms with non-integer power levels are rare, and supporting them would add room-version-dependent conversion rules to the mapper, which otherwise does not need the room version.

### Redacted events

When an event is [redacted](https://spec.matrix.org/v1.19/client-server-api/#redactions), the server strips every key of `content` except those the [redaction algorithm](https://spec.matrix.org/v1.19/rooms/v11/#redactions) of the room version keeps. Most types arrive with an empty `content` (`m.room.message`, `m.room.name`, `m.room.topic`, `m.room.encrypted`…); a few state types keep some keys (`m.room.member` keeps `membership`, `m.room.create` keeps only `creator` up to room version 10).

1. **No dedicated representation.** A redacted content that no longer fits its model record is returned by the mapper as an `UnknownEventContent`, like any content that does not fit (type and raw content kept). The mapper keeps its `map(String type, Map<String, Object> content)` signature and does not need to know about redaction.
2. **Detection on the event.** `ClientEvent` and `ClientEventWithoutRoomId` offer `isRedacted()`, true when `unsigned.redacted_because` is present. `StrippedStateEvent` has no `unsigned` field and offers no such method. The application checks it before reading the content. Limits, to state in its Javadoc: servers *should*, not *must*, include `redacted_because`, so `false` does not prove the event is intact; `StrippedStateEvent` has no `unsigned`, so it has no such method.
3. **No log for an empty content.** An empty `content` (`{}`) that does not fit its record is the normal result of a redaction: the mapper returns `UnknownEventContent` without logging it as an unknown value. A non-empty content that does not fit is still logged ([server-version-compatibility.md](server-version-compatibility.md#5-unknown-values-closed-sets-follow-the-specification-open-sets-are-logged)).
4. **Partially kept contents use optional components.** A redacted content that still fits its record (for example `Member` with only `membership`) is returned as that record, with the missing fields **absent**, not replaced by their specification default. For example, `Create` must not report `room_version` `"1"` when the key was removed by a redaction in a room of version 1 to 10. This relies on the optional components already required for absent fields (see the known gaps in [`AGENTS.md`](../../AGENTS.md)); the default is applied by the caller, or by a dedicated accessor that documents it.

Out of scope of the mapper: applying a redaction received after the event, and the room-version rules it needs, belong to the [room state management](room-state-management.md) module.

Consequences, to take into account when implementing:

- `ClientEvent.UnsignedData#prevContent` and `SyncResponse.UnsignedData#prevContent` are `String`s today, while `prev_content` is an event content object that can itself be redacted. With B', it becomes a raw `Map<String, Object>` converted through the mapper like `content`.

### Raw representation: `Map<String, Object>`

The raw content of an event is a `Map<String, Object>`, as produced by the JSON codec when it decodes the response.

- The conversion of this map into a model class stays in `matrix-core`, so it is written once and behaves the same whatever the codec.
- Rejected: **the JSON text**. The codec would be called twice (once for the response, once for each event content) and `matrix-core` would do no conversion itself.
- Rejected: **a minimal tree type defined in `matrix-model`**. It adds a structure of its own to the model, and each codec would need custom code to produce it.

Consequences, to take into account when implementing:

- **`matrix-core` needs a generic `Map` → model class converter**: records and their canonical constructors, nested records, lists, maps, enums, and the identifier types built from strings (`UserId`, `RoomId`, `EventId`…).
- **JSON names**: the converter maps `snake_case` keys to the record components. Components whose name does not follow the JSON name must be handled (see the known gaps in [`AGENTS.md`](../../AGENTS.md), for example `replaceState`).
- **Numbers depend on the codec**: raw maps may contain different `Number` implementations. `RawEventContentConverter` accepts `Number` values, converts exact integers to integral component types, and rejects values that do not fit. Fractional numbers are accepted only by `Double` components (see [Serialization](#serialization-matrix-canonical-json)).
- **Reflection**: the converter reads the record components of `matrix-model` from `matrix-core`. The future `module-info.java` of `matrix-model` must allow it (`exports` is enough for public records).

### Type registry: in `matrix-core`, populated through `ServiceLoader`, duplicates rejected

- The event type registry lives in `matrix-core`, built by `EventMapperImpl` while constructing the client.
- SDK mappings are registered first; available `EventTypeProvider` contributions are loaded through `ServiceLoader`.
- Duplicate registrations throw `SDK_EVENT_REGISTER`; the registry does not log the rejection.
- The current application-service implementation does not yet provide a shared multi-user context; see [application-service-mode.md](application-service-mode.md#follow-up).

Implementation notes:

- **Core mapper duplicate mappings.** `EventMapperImpl` registers SDK mappings before external `EventTypeProvider` contributions. Duplicate mappings throw `SDK_EVENT_REGISTER`, so a contribution cannot replace a core SDK mapping.
- The SPI interface of the contributions (name, package, method that registers the mappings) and its documentation for application and add-on developers.
- **Dispatch inside a type.** Some contents are sealed interfaces whose record depends on a field: `m.room.message` on `msgtype`, `m.room.encrypted` on `algorithm`, and `m.key.verification.start` on `method`. `matrix-core` maps known discriminator values to their records and uses dedicated unknown-value fallback records for unrecognized values. When a known value's record cannot be built (for example, an `m.text` message without `body`), the mapper returns `UnknownEventContent` instead of the fallback.
- **Types with a variable part.** `m.secret_storage.key.<key ID>` (`events.e2ee.SecretStorageKeyDescription`) currently maps to `UnknownEventContent`; prefix-based mapping to `SecretStorageKeyDescription` remains unimplemented.
- **Contents that are maps.** `m.direct` (`Direct#rooms`) and `m.receipt` (`Receipt#receipts`) have dynamic keys; the converter fills their map components from those content keys.
- **Explicit `null`.** `m.identity_server` (`IdentityServer.BaseUrl`) and push values tell an explicit JSON `null` from an absent key; the converter maps them to a dedicated record.
- **JSON names not in snake_case.** Some keys are already camelCase (`sdpMid`, `sdpMLineIndex` of `m.call.candidates`): the converter must not assume snake_case for every key.
- **Values the specification tells clients to tolerate.** A non-boolean `allow_ip_literals` of `m.room.server_acl` is normalized to `true` (`ServerAcl#allowIpLiterals`), and an empty `alias` of `m.room.canonical_alias` is absent (`CanonicalAlias#alias`). The special invalid-value fallback for `m.space.child` `order` is not yet implemented.
- **Contents that stay valid when empty.** Some records have no required component, so a redacted (empty) content still fits them: `Reaction`, `VerificationDone`, and `Avatar`, where the absence of `url` means "no avatar". The mapper returns the record; the application calls `isRedacted()` when the difference matters.
- **Typed `otherProperties`.** A few nested records keep extra keys with typed values (`Map<String, Long>` in `PowerLevels.Notifications`, `Map<String, String>` in `Policy.PublicKeys`).

## Questions (all decided)

1. ~~Option~~: decided, B'.
2. ~~Raw representation~~: decided, see [Decisions](#decisions).
3. ~~Type registry~~: decided, see [Decisions](#decisions).
4. ~~`JsonCodec` SPI~~: decided, see [Decisions](#jsoncodec-contract-model-decoding-ordered-maps-for-event-contents): model decoding kept, event contents as ordered maps, `String` and `byte[]`, no equality across codecs for decoded maps, `serialize` writes Canonical JSON.
5. ~~Redacted events~~: decided, see [Redacted events](#redacted-events): `UnknownEventContent` when the content no longer fits, `isRedacted()` on the event, no log for an empty content, optional components for partially kept contents.
6. ~~`EventMapper`~~: decided, see [signature](#eventmapper-signature-mapstring-type-mapstring-object-content) and [access and caching](#access-to-the-mapper-and-caching).
7. ~~Serialization~~: decided, Matrix Canonical JSON, see [Decisions](#serialization-matrix-canonical-json). Non-representable values refused (`M_BAD_JSON`) when sending room event contents and signed objects, floats allowed in other bodies (`m.tag`); a value that does not fit its component returned as `UnknownEventContent` when decoding; written by each codec, with a Canonical JSON tool provided by `matrix-core` for libraries that cannot do it natively; every request body. Key order at decoding kept.

## Why before the API freeze

- Changing the type of the `content` component of the public event records (`EventContent` to a raw type, or the reverse) breaks source and binary compatibility.
- Changing the signature of `EventMapper` or of the `content(EventMapper)` methods (from the generic `<T> T` to `EventContent`, as B' proposes) breaks the code that uses them.
- A conversion method added to `JsonCodec` is a new SPI contract that every codec module must implement.

## Related documents

- [server-version-compatibility.md](server-version-compatibility.md): unknown values (decision 5) and their representation, still open.
- [extension-api.md](extension-api.md): add-on modules and their own model types (question 3, JSON codecs).
- [sync-async-endpoints.md](sync-async-endpoints.md): `/sync` background loop, the main producer of events.
