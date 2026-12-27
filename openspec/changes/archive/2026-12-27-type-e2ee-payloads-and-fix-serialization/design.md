# Design

## Context

The branch already holds staged signature changes for both methods, `Signed`, and `implements Signed` on the two key records. They precede this plan and are reviewed against it like any other code.

Observed with the Jackson 2 codec:

- writing a `UserId`, `DeviceId`, `KeyId` or enum map key fails with `JSON object keys must be strings`;
- decoding a `KeyId` map key fails, as `KeyId` has no single-string form known to the codec;
- writing `SignedKey` fails with `Unsupported JSON value type` (`Key` and `SignedKey` are classes, not records);
- `UnknownEventContent` is written as `{type, content}`.

The other three codecs share `ModelJsonMapper` and have not been probed.

## Goals / Non-Goals

**Goals:** fix these conversions once, in the shared mapper, and prove them with every codec.

**Non-Goals:**

- Signing, signature verification or any cryptography.
- Preserving unknown properties of signed objects, which would change record shapes. To be examined separately: signing clients may need it.
- Changing `eventType` handling of room events.

## Decisions

- **Key conversion lives in `ModelJsonMapper`**, on both paths, before the provider fallback. An explicit list of key types (string, identifier records including `KeyId`, `ProtocolEnumValue`) is used rather than `toString()`, so unsupported keys keep failing. Alternative: per-codec key serializers, rejected as four copies.
- **`KeyId` is an identifier record** (amended during the pull request review). `KeyId.of` and `toString` use the `KeyAlgorithm` wire values, so `of` rejects other letter cases, and every conversion path, including typed event content, goes through them. It is written as a string wherever it appears.
- **`Key` and `SignedKey` are handled explicitly by the mapper.** Alternative: turn them into a sealed interface with records, per the model convention, rejected here as a further API break.
- **The mapper unwraps `UnknownEventContent`.** Alternative: rebuild the nested maps in `EncryptionManagementImpl`, which leaves the same trap for other payloads.
- **New public record `model.e2ee.SignatureUploadFailure(errcode, error)`**, `errcode` required. Alternative: make `ErrorBody` public, rejected as it is internal and carries `retry_after_ms`.
- **`sendToDevice` keeps `eventType` and checks it against each content.** It allows an empty message map. Alternative: derive the type from the contents, rejected as ambiguous for empty or mixed maps.
- **`Signed` stays an open interface**, so add-ons can provide signed objects.

## Risks / Trade-offs

- A provider may decode some maps without going through the mapper → contract tests run for all four codecs.
- Callers relying on the loose types no longer compile → pre-release, recorded in the changelog.
- An unknown event content no longer decodes from its own JSON, which holds no type → accepted; the SDK builds it from the event envelope.
- Unknown properties of a signed object are dropped on decode, so re-serializing it may not match the signed bytes → documented as a limitation.
