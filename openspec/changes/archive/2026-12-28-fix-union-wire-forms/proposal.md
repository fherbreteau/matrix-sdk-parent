## Why

Several sealed unions of `matrix-model` are handled as ordinary records, so their JSON is not the Matrix wire form. Observed with the Jackson 2 codec; the write path is shared by all four codecs:

| Value | Written | Specified |
|---|---|---|
| `PushAction.Notify` | `{}` | `"notify"` |
| `PushAction.SetTweak` | `{"set_tweak":"sound","value":{"value":"d"}}` | `{"set_tweak":"sound","value":"d"}` |
| `CallVersion.V1` | `{"value":"1"}` | `"1"` |
| `IdentityServer.BaseUrl.Url` | `{"value":"https://…"}` | `"https://…"` |

Reading a `PushAction` fails for both variants, so no push rule with actions can be read, and `m.push_rules` account data is returned as unknown content. Setting push rules or rule actions sends invalid bodies.

## What Changes

- `PushValue` scalars, `CallVersion` and `IdentityServer.BaseUrl.Url` are written as scalars.
- `PushAction` is written and read as `"notify"` or as a `set_tweak` object, by the codecs and by the event mapper.
- The historical actions `dont_notify` and `coalesce` are removed from the action arrays that are read, as the specification requires and the `PushAction` Javadoc already states.

`getPushRules` calls `GET /_matrix/client/v3/pushrules` because the URI builder drops the trailing slash of the specified path, which Synapse rejects. The builder now keeps it.

Out of scope: unrecognised actions other than the two historical ones keep failing to decode (see design).

## Capabilities

### Modified Capabilities

- `json-codecs`: scalar and action unions use their Matrix wire form.
- `sdk-api-and-models`: requests keep the trailing slash of the specified path.

## Impact

`matrix-core` (`ModelJsonMapper`, `AbstractNeutralJsonCodec`, `RawEventContentConverter`, `UriBuilder`); no codec module changes expected. Two public static methods are added to `ModelJsonMapper`; no existing source or binary API changes. The written JSON changes from forms that are invalid per the specification to the specified ones.
