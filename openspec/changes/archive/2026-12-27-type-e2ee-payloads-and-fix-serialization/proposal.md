# Proposal

## Why

The end-to-end encryption operations cannot exchange real key material: the shared model mapper rejects identifier map keys and one-time key values, and the codecs cannot decode key identifiers used as map keys. Existing tests use empty maps and a fake codec, so this went unnoticed. The signature upload and to-device methods are also loosely typed, and should be tightened while the API is not yet frozen.

## What Changes

- **BREAKING**: `uploadSignatures` accepts `Map<UserId, Map<String, Signed>>` and returns `Map<UserId, Map<String, SignatureUploadFailure>>`.
- **BREAKING**: `sendToDevice` accepts `Map<UserId, Map<DeviceId, EventContent>>`, and rejects a content whose event type differs from the `eventType` argument.
- Add the `Signed` interface (implemented by `DeviceKeys` and `CrossSigningKey`) and the `SignatureUploadFailure` record to `matrix-model`. No internal type is exposed by the public API.
- Serialize and decode identifier, key identifier and protocol enum map keys with all four codecs.
- Serialize and decode one-time and fallback keys, both unsigned and signed.
- Serialize an unknown event content as its raw content, without an SDK wrapper.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `sdk-api-and-models`: typed signature upload and to-device operations.
- `json-codecs`: typed map keys, one-time keys and unknown event content.

## Impact

- `matrix-model`: `e2ee` package (`Signed`, `SignatureUploadFailure`, `DeviceKeys`, `CrossSigningKey`).
- `matrix-core`: `EncryptionManagement` and its implementation, internal bodies, `ModelJsonMapper`.
- `matrix-tck`: codec contract tests and record shapes.
- Source compatibility breaks for callers of the two methods. Their erased signatures are unchanged, so previously compiled callers link but can fail at runtime.
- `CHANGELOG.md` and Javadoc. No new dependency.
