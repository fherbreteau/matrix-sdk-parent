## Why

Many record components that stand for a namespaced `m.` key of the Matrix specification are read and written under another name. A `TextMessage` is sent with `m_mentions`, `m_relates_to` and `m_new_content`, and the `m.mentions` of a received message stays in `otherProperties`. Mentions, replies, edits, reactions, threads and verification events therefore do not work.

The same defect affects other components:

| Component | Written or read as | Specified key |
|---|---|---|
| `mMentions`, `mNewContent`, `mRelatesTo` (messages, `Sticker`, `Reaction`, encrypted and verification contents) | `m_mentions`, `m_new_content`, `m_relates_to` | `m.mentions`, `m.new_content`, `m.relates_to` |
| `RelatesTo.mInReplyTo` | `m_in_reply_to` | `m.in_reply_to` |
| `Create.mFederate` | `m_federate` | `m.federate` |
| `Topic.mTopic`, `TopicContentBlock.mText` | `mTopic`, `m_text` | `m.topic`, `m.text` |
| `UserProfileResponse.mTz` | `mTz` | `m.tz` |
| The nine components of `CapabilitiesResponse.Capabilities` | for example `change_password` | for example `m.change_password` |
| `RoomSummary.heroes`, `invitedMemberCount`, `joinedMemberCount` | `heroes`, `invited_member_count`, `joined_member_count` | `m.heroes`, `m.invited_member_count`, `m.joined_member_count` |

So capabilities and `/sync` room summaries are currently never decoded from a conforming server.

## What Changes

- Every component above is read and written under its specified key, by all four codecs and by the event mapper.
- An absent `m.` component is left out of the JSON instead of being written as `null`, and an empty `m.new_content` is left out instead of being written as `{}`.
- The wrong names are no longer read as aliases. Such keys are preserved in `otherProperties` where the record has one.
- The codec TCK covers these keys.
- The "Known defect" warnings of the custom events guide are removed.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `json-codecs`: namespaced `m.` keys are mapped exactly and omitted when absent.
- `testing-and-conformance`: the shared codec TCK covers the namespaced keys.

## Impact

- Code: `ModelJsonMapper` and `RawEventContentConverter` in `matrix-core`; tests in `matrix-core` and `matrix-tck`. No change to `matrix-model` signatures.
- Compatibility:
  - Existing source code is not broken, and binary compatibility is kept.
  - Serialization changes: the listed keys get their specified names. JSON produced by an earlier build with the wrong names no longer fills these components.
  - It cannot be done through an extension, since the shared mapper is not replaceable.
- Out of scope: optional components without an `m.` key are still written as `null` (for example `"format": null`). This needs its own change.
- Dependency: the guide warnings only exist on pull request #76. They are removed after it is merged.
