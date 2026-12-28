# Room version features

How the SDK handles operations that only work in some [room versions](https://spec.matrix.org/v1.19/rooms/), such as knocking or restricted join rules.

Status: **accepted**, implemented (the application service mode sharing of the cache waits for that mode).

## Problem

The version of a room fixes its rules for its whole life: it never changes, and a room only gets newer rules through a [room upgrade](https://spec.matrix.org/v1.19/client-server-api/#room-upgrades), which creates a new room. Some client operations depend on these rules. The specification lists them in its [feature matrix](https://spec.matrix.org/v1.19/rooms/#feature-matrix):

| Feature | Room versions | Operations of the SDK concerned |
|---|---|---|
| Knocking | 7 and later | `POST /knock/{roomIdOrAlias}`; setting the `knock` join rule (`m.room.join_rules`) |
| Restricted join rules | 8 and later | setting the `restricted` join rule, with its `allow` conditions |
| `knock_restricted` join rule | 10 and later | setting the `knock_restricted` join rule |
| Additional room creators | 12 and later | `additional_creators` in the `creation_content` of `POST /createRoom`, and in `POST /rooms/{roomId}/upgrade` |

The specification only says that these features are "expected to work" in the room versions that support them ([join rules](https://spec.matrix.org/v1.19/client-server-api/#mroomjoin_rules)). Using them in an older room does not always fail:

- **Certain**: for `additional_creators` on `/upgrade`, the specification says the field "is ignored and has no effect" when the target room version does not support additional creators ([room_upgrades.yaml](https://spec.matrix.org/v1.19/client-server-api/#post_matrixclientv3roomsroomidupgrade)).
- **Verified against Synapse 1.164.1** (`RoomVersionSynapseIntegrationTest`), not guaranteed by the specification for other homeservers: a `knock` join rule in a version 6 room, a `restricted` one in a version 7 room and a `knock_restricted` one in a version 9 room are accepted (`200`) and have no effect. Joining through the `allow` conditions fails with `403`; knocking fails with `500`.

So the application may get no error at all, only a room that does not behave as requested.

This is different from the [server version](server-version-compatibility.md): a server may support a feature before advertising its specification version (unstable features), which is why features newer than the server are [sent anyway](server-version-compatibility.md#3-feature-newer-than-the-server-sent-anyway). The rules of a room version are fixed by the specification and known in advance: when the room version is known, the SDK can tell for certain whether the operation can work.

## Decisions

1. **Room version instead of server version.** For the operations of the table above, the SDK checks the version of the room, not the specification versions advertised by the server.
2. **The operation is refused locally** when the room version is known not to support the feature: nothing is sent to the server.
3. **The refusal is logged** at `WARNING` level, with the room ID, its room version, the feature, the room versions that support it, and the fact that the room must be [upgraded](https://spec.matrix.org/v1.19/client-server-api/#post_matrixclientv3roomsroomidupgrade) to use it. The application also gets an exception, so an application that logs it reports the refusal twice: accepted.
4. **Exception: `RoomUpgradeRequiredMatrixException`**, extending `MatrixException`, code `SDK_ROOM_UPGRADE_REQUIRED`, with the room ID, the room version, the feature and the room versions that support it. No Matrix code fits: `M_UNSUPPORTED_ROOM_VERSION` means that the *server* does not support a room version ([exceptions.md](exceptions.md)).
5. **Where the room version comes from.**
   - From the request when it carries it: `room_version` of `POST /createRoom` (or, when absent, the `default` of the [`m.room_versions` capability](https://spec.matrix.org/v1.19/client-server-api/#mroom_versions-capability)), and `new_version` of `POST /rooms/{roomId}/upgrade`.
   - Otherwise from the `room_version` of the `m.room.create` state event (`GET /rooms/{roomId}/state/m.room.create`), read once per room.
   - The version read is **cached by room ID**. A room version never changes, so the cache never needs invalidation. It is the only room information the SDK keeps ([room-state-management.md](room-state-management.md)).
6. **Room version unknown or not readable** (not a member, for example before knocking; or an identifier the SDK does not know, room versions being an open set, such as the unstable `org.matrix.hydra.11`): the request is **sent**, and the unknown version is logged as any [unknown value of an open set](server-version-compatibility.md#5-unknown-values-closed-sets-follow-the-specification-open-sets-are-logged). The SDK only refuses when it knows the room version does not support the feature.
7. **`additional_creators` on `/upgrade` towards a room version without additional creators is refused** like the other cases, although the specification defines it as ignored: the application asked for something that will not happen.
8. **Generic state events.** The check applies to the typed contents of the SDK (for example a `JoinRules` content sent through a generic state method), not to raw maps.

## Implementation

- **Checked operations.** `knockRoom` with a room ID, `sendState` with a `JoinRules` content, `createRoom` with a non-empty `additional_creators`, and `upgrade` with a non-empty list of additional creators.
- **Not checked.** A knock by alias (finding its version would need to resolve it first), and `initial_state` of `createRoom`, whose contents are raw maps (decision 8).
- **The cache.** 10 000 rooms per client, least recently used first out, shared by all the room handles of a client. An evicted version is read again. Concurrent first lookups of a room may each read it. Only versions actually read, or given to `createRoom` and `upgrade` in a successful request, are kept. In [application service mode](application-service-mode.md), not implemented yet, the cache is to belong to the shared context, since the room version does not depend on the user; a version read by one virtual user is then visible to the others, which only reveals the version of a room whose ID they already know.
- **`m.room.create` without `room_version`** is version 1, except when its content holds nothing but `creator`: up to room version 10 a redacted event looks like that, so the version is then unknown.
- **The feature table** (the [feature matrix](https://spec.matrix.org/v1.19/rooms/#feature-matrix)) is part of the SDK (`RoomUpgradeRequiredMatrixException.Feature`): a new room version needs an SDK update before its features are allowed; until then it is an unknown version (decision 6), so the request is sent.
- **Knocking** usually happens before joining, when `m.room.create` is not readable: the check is then skipped (decision 6). The room summary (`GET /room_summary/{roomIdOrAlias}`, Matrix v1.15) could give the version before joining; not retained for now.

## Related documents

- [server-version-compatibility.md](server-version-compatibility.md): server versions, features sent anyway, unknown values of open sets.
- [exceptions.md](exceptions.md): exception hierarchy, including `RoomUpgradeRequiredMatrixException`.
- [event-content-typing.md](event-content-typing.md#power-levels-of-rooms-older-than-version-10-not-supported): power levels of rooms older than version 10, not supported.
- [room-state-management.md](room-state-management.md): no room state kept by the initial SDK.
