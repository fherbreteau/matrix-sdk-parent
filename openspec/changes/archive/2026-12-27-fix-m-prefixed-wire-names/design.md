## Context

`ModelJsonMapper.toWireName` converts camel case to snake case, so `mMentions` becomes `m_mentions`. `RawEventContentConverter` holds a second copy of the rule. Exceptions are listed by component name only in `explicitWireName`. Records must not carry serialization annotations.

## Decisions

### 1. The namespaced rules apply to SDK model records only

Applications define their own content records, converted by the same mapper, and the user guide tells them that component names become snake case keys. Applying a new rule to every record would silently rename the key of a component such as `mValue`. The rules of decisions 2 to 4 therefore apply only to records in a package of `io.github.fherbreteau.matrix_client.model`.

### 2. One lookup per record type

`ModelJsonMapper.wireName(Class<?> recordType, String componentName)` is the single entry point used for writing, reading and extra-property capture. For an SDK model record:

- `mXxxYyy` maps to `m.xxx_yyy`, except `mReadPrivate` (`m.read.private`), which stays an explicit name;
- the `Capabilities` and `RoomSummary` components, which lack the `m` prefix, are listed per record type. A lookup by name alone is rejected: `LoginFlow.getLoginToken` must stay `get_login_token`.

Other records keep the current conversion. `toWireName` and `explicitWireName` do not change. Renaming the components to `mChangePassword` and so on is rejected, because it breaks the public API.

### 3. No alias on reading for `m.` keys

The fallback that reads a key spelled like the Java component is skipped when the wire name starts with `m.`, so that an event key such as `mMentions` is never taken as a mention.

### 4. Absent `m.` components are omitted

A `null` component of an SDK model record with an `m.` wire name is not written. An empty `m.new_content` is not written either: the message records turn `null` into an empty map, and changing that would alter the public behavior of the model.

### 5. One naming rule

`RawEventContentConverter` drops its own `wireName` and uses the mapper's. It still reads `m.read` and `m.read.private` into components named `m_read` and `m_read_private`, as before, so that application records are not affected.

## Risks

- A future SDK component starting with `m` and an upper case letter is read as namespaced. This is the existing naming convention of `matrix-model`.
- A future non-prefixed `m.` component can be missed. The TCK case for each affected record documents the expected keys.
