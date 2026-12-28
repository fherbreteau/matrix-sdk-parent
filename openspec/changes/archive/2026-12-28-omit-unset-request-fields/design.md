## Context

All four codecs write through `ModelJsonMapper.toJsonValue`; Gson's `serializeNulls()` only affects its fallback conversion of unsupported classes. The rule therefore lives in one place.

## Decisions

- **Omit in the shared mapper, for SDK records only.** SDK records are those of `io.github.fherbreteau.matrix_client.model` and of `core.internal.model`. A Java `null` component means "absent" there (model conventions). Application records keep their current behaviour: the SDK does not know what their `null` means, and the existing requirement on their naming includes it.
- **Omit for every SDK record, not only request bodies.** The mapper does not know whether a record is a request, and nested records (event contents, filters, power levels) are sent in requests too.
- **Never touch maps and lists.** Their `null`s were put there by the caller or received from a server, and raw event content must be preserved.
- **Required nullable components are listed in the mapper**, currently only `SetPusherRequest.kind`: `matrix-model` cannot carry serialization annotations. Request bodies of `/_matrix/client` v1.19 were reviewed through the model Javadoc and records; no other was found.
- **Explicit-null records become `null`** (`NoIdentityServer`, `NullValue`). The decision to omit is taken on the Java component before conversion, so the key is kept with `null`.

Rejected: `serializeNulls`-like options per codec (four places to keep in sync) and a `Map` body per endpoint (the workaround this change removes).

## Risks / Trade-offs

- A nullable component that the specification requires and that is not listed would now be absent instead of `null` → the list is in one place, next to a test.
- A caller comparing serialized JSON textually sees a different shape.
