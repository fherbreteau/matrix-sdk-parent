## Why

Every codec writes an unset record component as `"field": null`. Homeservers reject some of these bodies: Synapse refuses `CreateRoomRequest` serialized this way, and refuses `"password": null` on `/register`. Absent and `null` also differ in the specification: an unset `IdentityServer.baseUrl` written as `null` means "use no identity server".

## What Changes

- Records of the SDK (`matrix-model` and the internal request bodies of `matrix-core`) omit unset components when written.
- `null` is still written where it carries a meaning or belongs to the caller: `SetPusherRequest.kind` (deletes the pusher), `IdentityServer.BaseUrl.NoIdentityServer`, `PushValue.NullValue`, map entries (raw event content, extra properties) and list elements.
- The two explicit-null values are written as JSON `null`; they were written as `{}`.
- Records defined by applications are unchanged.
- `ApplicationService#registerUser` sends a `RegisterRequest` instead of a hand-built map.

Out of scope: the wire form of the other push values and push actions (`Notify`, `SetTweak`, `StringValue`, ...), which is wrong for a different reason.

## Capabilities

### Modified Capabilities

- `json-codecs`: SDK records omit unset components, with the exceptions above.

## Impact

`ModelJsonMapper` in `matrix-core`, used by the Jackson 2, Jackson 3, Gson and JSON-B codecs; no codec module changes. No source or binary API change. The written JSON changes: keys that held `null` are now absent; decoding reads both the same way.
