## ADDED Requirements

### Requirement: Codecs keep the naming of application records
The namespaced-key rules MUST NOT change how a record defined outside the SDK model is read or written.

#### Scenario: Application record has a component starting with m
- **WHEN** an application record with a `mValue` component holding no value is serialized
- **THEN** the JSON holds `"m_value": null`, as before

### Requirement: Codecs map namespaced Matrix keys exactly
Every JSON codec and the event mapper MUST read and write each record component of the SDK model that stands for a namespaced `m.` key under exactly that key, and MUST NOT read another spelling as that component.

#### Scenario: Message with mentions, relation and new content is round-tripped
- **WHEN** a message holding `m.mentions`, `m.relates_to` with `m.in_reply_to`, and `m.new_content` is decoded and serialized again
- **THEN** the components are filled, none of these keys is in `otherProperties`, and the written keys are the same

#### Scenario: Capabilities and room summary are decoded
- **WHEN** a response holds `m.` capabilities or an `m.` room summary
- **THEN** the corresponding components are filled

#### Scenario: Another spelling is received
- **WHEN** an object holds `m_mentions` or `mMentions`
- **THEN** the mentions component stays absent and the key is kept in `otherProperties`

#### Scenario: Unprefixed key with the same component name
- **WHEN** a login flow holds `get_login_token`
- **THEN** it is read and written without the `m.` prefix

### Requirement: Codecs omit absent namespaced keys
Every JSON codec MUST leave out an absent `m.` component of an SDK model record, and an empty `m.new_content`.

#### Scenario: Plain text message is serialized
- **WHEN** a text message without mentions, relation or new content is serialized
- **THEN** the JSON holds no `m.mentions`, `m.relates_to` or `m.new_content` key
