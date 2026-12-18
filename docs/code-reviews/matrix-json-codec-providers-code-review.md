# Code review: JSON codec providers

Reviewed: `matrix-json-gson`, `matrix-json-jackson2`, `matrix-json-jackson3`, and `matrix-json-jsonb`, against the `JsonCodec` SPI, model mapping rules, and the event-content/canonicalization architecture. Scope is limited to these four providers; no production code was changed.

## Findings

### 1. JSON-B does not serialize SDK identifier records as scalar strings

- **Location:** `matrix-json-jsonb/src/main/java/io/github/fherbreteau/matrix_client/jsonb/JsonbJsonCodec.java:119-136`
- **Category:** Future compatibility
- **Severity:** Major
- **Scenario:** Serializing a record identifier such as `UserId` uses the generic record branch and writes an object with its component name, rather than the scalar JSON string required by the model/codec contract. The Jackson providers delegate to `ModelJsonMapper.toJsonValue`, which provides the shared identifier handling; JSON-B does not.
- **Reference:** `docs/architecture/event-content-typing.md`, “JsonCodec contract: model decoding, ordered maps for event contents” (identifier types built from strings); `docs/architecture/shared-json-model-mapping.md`, behavior requirements.
- **Fix direction:** Normalize identifiers to their wire string before the generic-record branch, preferably by adopting the shared `ModelJsonMapper` conversion. Add JSON-B contract cases for representative identifier types and compare provider wire output.

### 2. JSON-B model mapping omits the shared explicit wire-name exceptions

- **Location:** `matrix-json-jsonb/src/main/java/io/github/fherbreteau/matrix_client/jsonb/JsonbJsonCodec.java:129, 240-244, 265-274`
- **Category:** Future compatibility
- **Severity:** Major
- **Scenario:** A model record containing an exceptional component such as `homeServer`, `matrixImageSize`, or `_default` serializes with the generic snake-case name and/or deserializes from the wrong key. A record with `otherProperties` may then treat the correctly named wire key as an unknown extra instead of assigning it to the declared component.
- **Reference:** `docs/architecture/shared-json-model-mapping.md`, responsibility to apply the common explicit Matrix wire-name exceptions in both directions.
- **Fix direction:** Use the shared component-to-wire-name mapping for JSON-B normalization, field lookup, and extra-key classification. Add round-trip coverage for each explicit exception and ensure declared aliases never leak into `otherProperties`.

### 3. JSON-B rejects parameterized targets other than exactly `List` and `Map`

- **Location:** `matrix-json-jsonb/src/main/java/io/github/fherbreteau/matrix_client/jsonb/JsonbJsonCodec.java:184-205`
- **Category:** Future compatibility
- **Severity:** Major
- **Scenario:** A caller requests a supported generic record or a collection abstraction such as `Collection<T>` through `TypeRef<T>`; only raw `List.class` and `Map.class` are handled, and other parameterized shapes throw `Unsupported target type`. This also prevents nested parameterized model fields from being decoded consistently with the Jackson providers.
- **Reference:** `JsonCodec` contract in `matrix-core/src/main/java/io/github/fherbreteau/matrix_client/core/codec/JsonCodec.java` supports parameterized target types; `docs/architecture/event-content-typing.md` requires codec parity.
- **Fix direction:** Implement recursive conversion for the same parameterized collection, map, and record shapes supported by the SPI/TCK, or explicitly narrow/document the SPI contract and enforce that restriction consistently. Add nested generic and parameterized-record TCK cases.

### 4. JSON-B unchecked Boolean conversion accepts non-boolean JSON values

- **Location:** `matrix-json-jsonb/src/main/java/io/github/fherbreteau/matrix_client/jsonb/JsonbJsonCodec.java:170-171`
- **Category:** Future compatibility
- **Severity:** Major
- **Scenario:** A malformed payload supplies a string, number, or JSON null for a primitive/boxed Boolean component. The expression `node == JsonValue.TRUE` returns `false` for every value except JSON true, silently converting invalid input rather than rejecting it. A caller receives a valid-looking model with incorrect flags.
- **Fix direction:** Require `TRUE` or `FALSE` JSON kinds explicitly; for all other kinds throw a mapping exception. Cover true, false, null, and wrong-kind values in JSON-B tests.

### 5. JSON-B enum conversion has a provider-specific non-spec fallback for `Presence`

- **Location:** `matrix-json-jsonb/src/main/java/io/github/fherbreteau/matrix_client/jsonb/JsonbJsonCodec.java:208-220`
- **Category:** Future compatibility
- **Severity:** Minor
- **Scenario:** A JSON value with a different case from the declared enum wire token is accepted only by JSON-B through `equalsIgnoreCase`; the other providers require exact `toString()` match. Identically malformed input therefore decodes differently depending on the selected provider and can conceal an upstream contract violation.
- **Reference:** `docs/architecture/event-content-typing.md` requires equivalent behavior across all JSON codecs; the Matrix presence values are defined by [Matrix v1.19 Client-Server API, Presence](https://spec.matrix.org/v1.19/client-server-api/#presence).
- **Fix direction:** Apply one exact wire-token rule consistently across providers, or document a deliberate case-insensitive protocol rule and encode it in the shared TCK.

### 6. Gson and JSON-B do not share the central model mapper

- **Location:** `matrix-json-gson/src/main/java/io/github/fherbreteau/matrix_client/gson/GsonJsonCodec.java:282-353, 355-411`; `matrix-json-jsonb/src/main/java/io/github/fherbreteau/matrix_client/jsonb/JsonbJsonCodec.java:112-155, 230-299`
- **Category:** Future compatibility
- **Severity:** Major
- **Scenario:** Model wire-name fixes and extra-property semantics implemented in `ModelJsonMapper` are independently implemented (and incomplete) in these providers. A shared-core fix can therefore make Jackson providers correct while Gson/JSON-B continue emitting or decoding different model shapes. This is already observable for JSON-B identifier and exception-name handling (findings 1-2).
- **Reference:** `docs/architecture/shared-json-model-mapping.md` specifies the shared helper as the common model conversion contract; the document’s adoption-order text still identifies Gson/JSON-B adoption as follow-up.
- **Fix direction:** Adopt `ModelJsonMapper` for provider-independent model normalization, component names, extras, and record conversion; leave native JSON tree handling and scalar adapters local. Extend provider TCK cases before claiming parity.

### 7. Gson collection conversion produces immutable lists and disallows null elements

- **Location:** `matrix-json-gson/src/main/java/io/github/fherbreteau/matrix_client/gson/GsonJsonCodec.java:142-149`
- **Category:** Future compatibility
- **Severity:** Minor
- **Scenario:** A valid JSON array containing `null` fails during `List.copyOf`, and every successfully decoded `List<T>` is immutable while other codecs return mutable lists. Callers depending on nullable array entries or mutating decoded lists therefore observe provider-specific failure/behavior.
- **Reference:** `docs/architecture/event-content-typing.md` defines raw event-content lists as containing `null` and requires provider-neutral decoding; the Matrix JSON representation permits null values (see [Matrix v1.19 Canonical JSON](https://spec.matrix.org/v1.19/appendices/#canonical-json)).
- **Fix direction:** Preserve JSON null elements and align collection mutability with the SPI’s documented behavior (or explicitly specify immutable results uniformly). Add `List<Object>` null-element and mutability parity tests.

### 8. Gson JSON-B and Jackson enum wire values depend on overridable `toString()`

- **Location:** `matrix-json-gson/src/main/java/io/github/fherbreteau/matrix_client/gson/GsonJsonCodec.java:233-239, 364-365`; `matrix-json-jsonb/src/main/java/io/github/fherbreteau/matrix_client/jsonb/JsonbJsonCodec.java:117-118, 208-220`; `matrix-json-jackson2/src/main/java/io/github/fherbreteau/matrix_client/jackson2/Jackson2JsonCodec.java:193-202`; `matrix-json-jackson3/src/main/java/io/github/fherbreteau/matrix_client/jackson3/Jackson3JsonCodec.java:230-239`
- **Category:** Future compatibility
- **Severity:** Major
- **Scenario:** If enum `toString()` is changed for presentation, serialization emits a different wire token and deserialization stops recognizing the protocol value. A model enum such as `EventFormat` deliberately overrides `toString()` to produce lowercase wire values, demonstrating that serialization semantics currently rely on presentation behavior.
- **Reference:** Closed Matrix value sets include [room member membership](https://spec.matrix.org/v1.19/client-server-api/#mroommember); SDK enum wire values are described in `docs/architecture/server-version-compatibility.md`, decision 5.
- **Fix direction:** Define explicit stable wire-value mapping separate from presentation `toString()` (or formalize an SDK enum wire-value interface). Round-trip all enums and ensure a `toString()`-only presentation change cannot alter serialization.

### 9. Gson provider emits a Javadoc warning

- **Location:** `matrix-json-gson/src/main/java/io/github/fherbreteau/matrix_client/gson/GsonJsonCodec.java:44`
- **Category:** Future compatibility
- **Severity:** Minor
- **Scenario:** Javadoc generation reports `use of default constructor, which does not provide a comment`; this makes the reviewed module fail the requested zero-warning documentation check.
- **Fix direction:** Add a documented explicit public constructor or otherwise document the default constructor, then rerun the bounded Javadoc command and confirm zero warnings.

## Validation

- `./mvnw -B -ntp -pl matrix-json-gson,matrix-json-jackson2,matrix-json-jackson3,matrix-json-jsonb -am clean compile javadoc:javadoc` — **BUILD SUCCESS**, all four codecs and dependencies compiled. Javadoc emitted exactly one warning: `matrix-json-gson/src/main/java/io/github/fherbreteau/matrix_client/gson/GsonJsonCodec.java:44: warning: use of default constructor, which does not provide a comment`; no other Javadoc warnings were reported.
- `./mvnw -B -ntp -pl matrix-tck -am test` — **BUILD SUCCESS**; TCK contract tests passed for Gson, JSON-B, Jackson 2, and Jackson 3 (14 tests per provider, no failures). Provider-specific mapping gaps above are not all covered by the existing TCK.
- An initial non-clean Javadoc invocation failed in `matrix-core` with `Unable to compute stale date` for a stale `target/reports/apidocs/options` path. Re-running from `clean` completed and exposed the single Gson warning.
