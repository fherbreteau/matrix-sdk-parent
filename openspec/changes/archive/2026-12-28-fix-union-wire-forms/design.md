## Context

All codecs write through `ModelJsonMapper.toJsonValue`. Reading happens in two places: `ModelJsonMapper` / `AbstractNeutralJsonCodec` for responses, and `RawEventContentConverter` for event contents. `PushValue`, `CallVersion` and `BaseUrl` are already read correctly; `PushAction` is read by neither.

## Decisions

- **Explicit cases in the shared mapper**, next to those for `NullValue` and `NoIdentityServer`. `matrix-model` cannot carry serialization annotations. Rejected: a generic "one-component record is its value" rule, which would also apply to records that are JSON objects.
- **One `PushAction` reader in `ModelJsonMapper`**, used by both read paths so that they cannot diverge.
- **Historical actions are dropped while converting a list of actions**, at any depth (`PushRule`, `Notification`, `ActionsBody`, `SetPushRuleRequest`, `m.push_rules`). A `dont_notify` requested alone, not in a list, fails: there is nothing to remove it from.
- **Unrecognised actions fail to decode.** The specification defines `notify` and `set_tweak` only, and the project treats sets closed by the specification as closed (server version compatibility, decision 5). Tweak names are open and are kept as `String`. Unknown keys of a `set_tweak` object are ignored, as for other records without `otherProperties`.
- **`value` of `set_tweak`**: an absent key gives a `null` reference; `"value": null` gives `PushValue.NullValue`.

## Risks / Trade-offs

- A homeserver returning a non-specified action makes `getPushRules` fail → it already fails today for every action. Accepting such actions would need a new `PushAction` variant in `matrix-model`, a separate public API change.
- A `set_tweak` value that is an object, an array or a non-integer number fails to decode, so one such rule makes `getPushRules` fail → `PushValue` only holds strings, integers, booleans and `null`, while the specification lets clients and push gateways agree on their own tweaks and states no type for their values. Reading actions failed entirely before this change. Supporting those values needs a public model change, to be planned separately.
- The Java API gains `ModelJsonMapper.toPushAction` and `isIgnoredElement`, needed by the event mapper in `core.internal`.
