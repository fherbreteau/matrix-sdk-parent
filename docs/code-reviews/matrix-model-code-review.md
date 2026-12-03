# Code review: `matrix-model`

Scope: production model types and their Matrix Client-Server API v1.19 representations. Findings are limited to Matrix specification compliance and future compatibility.

## Findings

### 1. Closed enums lack a uniform, stable wire-value contract

- **Location:** [Preset.java:12](../../matrix-model/src/main/java/io/github/fherbreteau/matrix_client/model/room/Preset.java#L12), [PushFormat.java:10](../../matrix-model/src/main/java/io/github/fherbreteau/matrix_client/model/push/PushFormat.java#L10), [ThirdPartyMedium.java:10](../../matrix-model/src/main/java/io/github/fherbreteau/matrix_client/model/account/ThirdPartyMedium.java#L10)
- **Category:** Future compatibility
- **Severity:** Major
- **Scenario:** Enum wire values differ from Java constant names in several ways: lowercase underscore values, lowercase values, custom short values, and tokens that match only because an enum overrides `toString()`. A serializer that relies on a general Java convention can emit invalid protocol values, while changing a presentation-oriented `toString()` can silently change wire behavior.
- **Reference:** [Create-room preset](https://spec.matrix.org/v1.19/client-server-api/#post_matrixclientv3createroom_request); [pusher format](https://spec.matrix.org/v1.19/client-server-api/#post_matrixclientv3pushersset_request_pusherdata); [3PID types](https://spec.matrix.org/v1.19/appendices/#3pid-types).
- **Fix direction:** Define an explicit stable wire-value contract for closed enums, independent of presentation methods, and require every codec and the TCK to use it.

### 2. Closed enum growth requires clients to upgrade the SDK

- **Location:** [Membership.java:12](../../matrix-model/src/main/java/io/github/fherbreteau/matrix_client/model/Membership.java#L12), [Preset.java:12](../../matrix-model/src/main/java/io/github/fherbreteau/matrix_client/model/room/Preset.java#L12)
- **Category:** Future compatibility
- **Severity:** Minor
- **Scenario:** A server returns a newly standardized closed-set value before an application upgrades the SDK; the codec cannot represent the value with the current enum and decoding fails. This matches project policy for closed sets, but makes codec/server version skew visible to users.
- **Fix direction:** Keep closed enums limited to specification-defined values and make unknown-value failures consistent and documented in the shared codec TCK.

### 3. Public records lock API and JSON shape early

- **Location:** [ClientEvent.java:34](../../matrix-model/src/main/java/io/github/fherbreteau/matrix_client/model/events/ClientEvent.java#L34), [SyncResponse.java:1](../../matrix-model/src/main/java/io/github/fherbreteau/matrix_client/model/sync/SyncResponse.java#L1)
- **Category:** Future compatibility
- **Severity:** Major
- **Scenario:** Adding a component to an exposed record changes its canonical constructor, component accessors, equality/hash semantics, and record serialization shape. Downstream source and binary clients that construct or pattern-match the record may break even if the new protocol field is optional.
- **Fix direction:** Before the first stable release, document record evolution as a compatibility policy and prefer nested extension maps or new response types where growth is expected. Keep serialization compatibility tests for record constructor/component changes.
