# Code review: `matrix-json-jackson2`

> **Review update (2026-12-16):** The existing findings below predate the shared `ModelJsonMapper`, Canonical JSON writer, and serialization-mode contract. The implementation has since changed substantially; do not treat those findings as current without revalidation. The current bounded review is recorded in [`matrix-json-codec-providers-code-review.md`](matrix-json-codec-providers-code-review.md), which covers all four providers. The original review is retained as historical context.

Reviewed component: Jackson 2 `JsonCodec` implementation and its interaction with the core codec SPI and Matrix model contracts.

Findings are ordered from highest to lowest severity. Locations refer to the reviewed working tree.

## Findings

### 1. Strict Canonical JSON requirements cannot be enforced per request body

- **Location:** [Jackson2JsonCodec.java:77](/Users/fherbreteau/Projects/Personal/matrix-sdk-parent/matrix-json-jackson2/src/main/java/io/github/fherbreteau/matrix_client/jackson2/Jackson2JsonCodec.java:77), [Jackson2JsonCodec.java:492](/Users/fherbreteau/Projects/Personal/matrix-sdk-parent/matrix-json-jackson2/src/main/java/io/github/fherbreteau/matrix_client/jackson2/Jackson2JsonCodec.java:492)
- **Category:** Matrix specification
- **Severity:** Major
- **Scenario:** A caller serializes a float such as `1.25` in a room event or signed object. The codec emits a decimal instead of rejecting it with `M_BAD_JSON`, as required by the accepted design. Rejecting the value universally would also break allowed float values in other request bodies.
- **Reference:** [Matrix v1.19 Canonical JSON](https://spec.matrix.org/v1.19/appendices/#canonical-json); [event size limits](https://spec.matrix.org/v1.19/client-server-api/#size-limits).
- **Fix direction:** Add a coordinated serialization-mode signal to `JsonCodec` or a core wrapper, allowing callers to identify strict event/signed-object payloads. Enforce Canonical JSON value restrictions only in strict mode; do not infer strictness from Java value types.

### 2. Parameterized target support is partial and has a raw fallback

- **Location:** [Jackson2JsonCodec.java:171](/Users/fherbreteau/Projects/Personal/matrix-sdk-parent/matrix-json-jackson2/src/main/java/io/github/fherbreteau/matrix_client/jackson2/Jackson2JsonCodec.java:171), [Jackson2JsonCodec.java:184](/Users/fherbreteau/Projects/Personal/matrix-sdk-parent/matrix-json-jackson2/src/main/java/io/github/fherbreteau/matrix_client/jackson2/Jackson2JsonCodec.java:184)
- **Category:** Future compatibility
- **Severity:** Major
- **Scenario:** A caller requests a parameterized type such as `Set<Record>`, a concrete collection/map type, or a parameterized record. The codec recursively supports only `List`/`Collection` and `Map`; other parameterized shapes fall through to Jackson tree conversion, which bypasses the codec’s custom record/wire-name handling. Raw `Set.class` instead reaches the generic `Map`/`List` branch, which returns a non-Set value and can fail at the call site.
- **Fix direction:** Support the collection/map abstractions intended by `TypeRef`, or reject unsupported `Type` shapes explicitly. Do not silently fall back to a conversion path with different model mapping rules.

### 3. Enum serialization uses overridable `toString()` as the protocol value

- **Location:** [Jackson2JsonCodec.java:329](/Users/fherbreteau/Projects/Personal/matrix-sdk-parent/matrix-json-jackson2/src/main/java/io/github/fherbreteau/matrix_client/jackson2/Jackson2JsonCodec.java:329), [Jackson2JsonCodec.java:137](/Users/fherbreteau/Projects/Personal/matrix-sdk-parent/matrix-json-jackson2/src/main/java/io/github/fherbreteau/matrix_client/jackson2/Jackson2JsonCodec.java:137)
- **Category:** Future compatibility
- **Severity:** Major
- **Scenario:** An enum's `toString()` is changed for display or diagnostics, or its protocol token differs from both `name()` and `toString()`. Serialization then emits a non-protocol value, or deserialization rejects a valid wire value.
- **Reference:** Example closed sets include [room member membership](https://spec.matrix.org/v1.19/client-server-api/#mroommember) and [room message pagination direction](https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv3roomsroomidmessages).
- **Fix direction:** Use explicit wire-value mapping for enums, or formalize a stable enum serialization contract separate from presentation `toString()`. Add round-trip tests for every enum with a wire token that differs from its constant name.

### 4. Absent declared fields can be misclassified as extra properties

- **Location:** [Jackson2JsonCodec.java:209](/Users/fherbreteau/Projects/Personal/matrix-sdk-parent/matrix-json-jackson2/src/main/java/io/github/fherbreteau/matrix_client/jackson2/Jackson2JsonCodec.java:209), [Jackson2JsonCodec.java:227](/Users/fherbreteau/Projects/Personal/matrix-sdk-parent/matrix-json-jackson2/src/main/java/io/github/fherbreteau/matrix_client/jackson2/Jackson2JsonCodec.java:227)
- **Category:** Future compatibility
- **Severity:** Major
- **Scenario:** A response record has an `otherProperties` component and a declared optional component that is absent in JSON. Because only present properties are marked consumed, a declared property name can be captured as unknown in cases involving wire aliases or mapping exceptions, rather than remaining an absent typed component. This can make reserialization emit conflicting data.
- **Fix direction:** Track all declared wire names independently of whether their values are present, and exclude them from extra-property capture. Preserve absent components as `null`.

### 5. Numeric conversion does not validate primitive target type or range

- **Location:** [Jackson2JsonCodec.java:99](/Users/fherbreteau/Projects/Personal/matrix-sdk-parent/matrix-json-jackson2/src/main/java/io/github/fherbreteau/matrix_client/jackson2/Jackson2JsonCodec.java:99), [Jackson2JsonCodec.java:102](/Users/fherbreteau/Projects/Personal/matrix-sdk-parent/matrix-json-jackson2/src/main/java/io/github/fherbreteau/matrix_client/jackson2/Jackson2JsonCodec.java:102)
- **Category:** Future compatibility
- **Severity:** Major
- **Scenario:** A fractional or out-of-range number is requested as `Integer` or `Long`. Jackson's `JsonNode.intValue()`/`longValue()` can truncate, round, or overflow instead of rejecting the input, allowing consumers to receive an incorrect model field.
- **Reference:** Matrix uses typed integer fields, for example in [key backup data](https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv3room_keyskeysroomidsessionid); Canonical JSON bounds apply only in relevant strict contexts ([Canonical JSON](https://spec.matrix.org/v1.19/appendices/#canonical-json)).
- **Fix direction:** Validate numeric token kind, exact integrality, and target range before conversion. Throw `CodecMatrixException` for values that do not fit, except where an explicit field-specific tolerance rule applies.

### 6. Any one-string record is treated as a string identifier

- **Location:** [Jackson2JsonCodec.java:145](/Users/fherbreteau/Projects/Personal/matrix-sdk-parent/matrix-json-jackson2/src/main/java/io/github/fherbreteau/matrix_client/jackson2/Jackson2JsonCodec.java:145), [Jackson2JsonCodec.java:147](/Users/fherbreteau/Projects/Personal/matrix-sdk-parent/matrix-json-jackson2/src/main/java/io/github/fherbreteau/matrix_client/jackson2/Jackson2JsonCodec.java:147)
- **Category:** Future compatibility
- **Severity:** Major
- **Scenario:** A non-identifier one-component record is decoded from a JSON string. Its constructor runs under a generic identifier rule, and reflective `setAccessible` may fail under JPMS or security restrictions.
- **Fix direction:** Restrict scalar-record conversion to known SDK identifier types or use an explicit adapter registry. Avoid forcing access to arbitrary record constructors.

### 7. Wire-name exceptions are incomplete and hard-coded

- **Location:** [Jackson2JsonCodec.java:253](/Users/fherbreteau/Projects/Personal/matrix-sdk-parent/matrix-json-jackson2/src/main/java/io/github/fherbreteau/matrix_client/jackson2/Jackson2JsonCodec.java:253)
- **Category:** Future compatibility
- **Severity:** Major
- **Scenario:** A model adds a property whose JSON name is punctuated, already camelCase, or otherwise differs from the default snake_case conversion. The property is decoded as absent or serialized under the wrong name; with `otherProperties` capture it may instead be mistaken for an unknown property.
- **Fix direction:** Build a complete, centrally tested mapping for all model exceptions. Add a model reflection test that verifies every documented wire-name exception is mapped in both serialization and deserialization.

### 8. Numeric timestamps are globally assumed to be milliseconds

- **Location:** [Jackson2JsonCodec.java:129](/Users/fherbreteau/Projects/Personal/matrix-sdk-parent/matrix-json-jackson2/src/main/java/io/github/fherbreteau/matrix_client/jackson2/Jackson2JsonCodec.java:129)
- **Category:** Future compatibility
- **Severity:** Minor
- **Scenario:** A custom model or future endpoint uses a numeric timestamp with a different unit. The codec silently converts it as milliseconds and yields a shifted instant.
- **Reference:** Client event timestamps are milliseconds since the Unix epoch ([room event format](https://spec.matrix.org/v1.19/client-server-api/#room-event-format)); this does not establish the unit for every custom target type.
- **Fix direction:** Apply epoch-millisecond conversion only to schema-defined fields. Avoid an unqualified generic numeric-to-`Instant` convention, or clearly constrain that convention to this SDK's modeled types.

### 9. Deserialization holds both a full JSON tree and the decoded result

- **Location:** [Jackson2JsonCodec.java:65](/Users/fherbreteau/Projects/Personal/matrix-sdk-parent/matrix-json-jackson2/src/main/java/io/github/fherbreteau/matrix_client/jackson2/Jackson2JsonCodec.java:65)
- **Category:** Memory consumption
- **Severity:** Minor
- **Scenario:** A large `/sync` response is first materialized as a Jackson tree and then converted into records/maps. Peak memory includes both object graphs during conversion.
- **Reference:** [Matrix `/sync` response](https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv3sync); size depends on the homeserver and subscribed timeline.
- **Fix direction:** Use Jackson's typed `ObjectReader`/`JavaType` path for ordinary records and generic containers, preserving tree conversion only for raw event-content maps and custom cases. Benchmark with large sync fixtures.

### 10. Decimal rendering does not yet implement the agreed Canonical JSON value policy

- **Location:** [Jackson2JsonCodec.java:491](/Users/fherbreteau/Projects/Personal/matrix-sdk-parent/matrix-json-jackson2/src/main/java/io/github/fherbreteau/matrix_client/jackson2/Jackson2JsonCodec.java:491), [Jackson2JsonCodec.java:496](/Users/fherbreteau/Projects/Personal/matrix-sdk-parent/matrix-json-jackson2/src/main/java/io/github/fherbreteau/matrix_client/jackson2/Jackson2JsonCodec.java:496)
- **Category:** Matrix specification
- **Severity:** Minor
- **Scenario:** Fractional `BigDecimal` and floating values are emitted in the general `serialize(T)` path without any way to signal strict event/signed-object context. The accepted architecture permits those values in some bodies but forbids them in others; the current SPI cannot distinguish these cases, and negative zero also needs strict-mode treatment.
- **Reference:** [Matrix v1.19 Canonical JSON](https://spec.matrix.org/v1.19/appendices/#canonical-json).
- **Fix direction:** Add the agreed strict serialization context to the core SPI, then apply integer/range/no-negative-zero rules only to strict payloads. Keep the general-body number policy separate and test alternate `Number` classes.
