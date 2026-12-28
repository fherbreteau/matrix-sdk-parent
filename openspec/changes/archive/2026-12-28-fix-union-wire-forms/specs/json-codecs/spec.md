## ADDED Requirements

### Requirement: Codecs write and read scalar unions as scalars
Every JSON codec MUST write a string, integer or boolean push value, a call version and an identity server URL as the JSON scalar it holds, not as an object.

#### Scenario: Scalar union is round-tripped
- **WHEN** a push value, a call version of either type or an identity server URL is serialized and decoded, alone or inside a record
- **THEN** the JSON holds the scalar and the decoded value equals the original

### Requirement: Codecs write and read push actions in their wire form
Every JSON codec and the event mapper MUST represent the notify action as the string `notify` and a tweak action as an object with `set_tweak` and, when present, `value`.

#### Scenario: Actions are round-tripped
- **WHEN** a list holding a notify action and tweak actions with a string value, a boolean value and no value is serialized and decoded
- **THEN** the JSON is `["notify",{"set_tweak":…,"value":…},…]` without a `value` key for the tweak that has none, and the decoded list equals the original

#### Scenario: Push rules account data is converted
- **WHEN** the event mapper converts `m.push_rules` content holding actions
- **THEN** it returns the typed content

#### Scenario: Unrecognised action
- **WHEN** a codec decodes an action that is neither specified nor historical
- **THEN** decoding fails with the shared codec exception

### Requirement: Historical push actions are ignored
Every JSON codec and the event mapper MUST remove `dont_notify` and `coalesce` from the lists of actions they read.

#### Scenario: Rule with only a historical action
- **WHEN** a rule with the actions `["dont_notify"]` is decoded
- **THEN** its actions are empty
