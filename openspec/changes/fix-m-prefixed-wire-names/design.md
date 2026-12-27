## Context

`ModelJsonMapper.toWireName` converts camel case to snake case, so `mMentions` becomes `m_mentions`. `RawEventContentConverter` holds a second copy of the rule. Exceptions are listed by component name only in `explicitWireName`. Records must not carry serialization annotations.

## Decisions

### 1. `m` followed by an upper case letter means `m.`

`toWireName` maps `mXxxYyy` to `m.xxx_yyy`. It replaces the special cases `mTz` and `mTopic`. `mReadPrivate` (`m.read.private`) stays in `explicitWireName`.

### 2. Names without the `m` prefix are mapped per record type

`Capabilities` and `RoomSummary` components do not follow the convention. A lookup keyed by record type and component name maps them. A lookup by name alone is rejected: `LoginFlow.getLoginToken` must stay `get_login_token`.

It is exposed as `ModelJsonMapper.wireName(Class<?> recordType, String componentName)`, the single entry point used for writing, reading and extra-property capture. `toWireName` and `explicitWireName` are kept.

Renaming the components to `mChangePassword` and so on is rejected, because it breaks the public API.

### 3. No alias on reading for `m.` keys

The fallback that reads a key spelled like the Java component is skipped when the wire name starts with `m.`, so that an event key such as `mMentions` is never taken as a mention.

### 4. Absent `m.` components are omitted

A `null` component with an `m.` wire name is not written. An empty `m.new_content` is not written either: the message records turn `null` into an empty map, and changing that would alter the public behavior of the model.

### 5. One naming rule

`RawEventContentConverter` drops its own `wireName` and uses the mapper's.

## Risks

- A future component starting with `m` and an upper case letter is read as namespaced. This is the existing naming convention of `matrix-model`.
- A future non-prefixed `m.` component can be missed. The TCK case for each affected record documents the expected keys.
