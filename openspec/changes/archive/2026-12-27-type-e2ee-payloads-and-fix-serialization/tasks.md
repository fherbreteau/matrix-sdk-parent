# Tasks

## 1. Codec conversions

- [x] 1.1 Convert typed map keys on write and read in `ModelJsonMapper`; verify with non-empty round trips and invalid-key cases in the codec contract for all four codecs
- [x] 1.2 Convert `Key` and `SignedKey` in both directions; verify contract tests for upload, claim and query payloads, including `fallback` present and absent
- [x] 1.3 Unwrap `UnknownEventContent` on write; verify a nested to-device body in the contract and that existing room and account data tests still pass

## 2. Typed API

- [x] 2.1 Add `SignatureUploadFailure`, use it in the response body and `uploadSignatures`, return an empty map when `failures` is absent; verify with tests and the record shape test
- [x] 2.2 Finalize `Signed` with Javadoc and `@spec https://spec.matrix.org/v1.19/appendices/#signing-json`; verify `./mvnw compile javadoc:javadoc` passes
- [x] 2.3 Reject mismatched event types in `sendToDevice`; verify no request is sent, and a typed content and the `*` device ID are accepted
- [x] 2.4 Update the Javadoc of both methods (identifiers, `*`, event type rule); verify the Javadoc check passes
- [x] 2.5 Add one breaking-change line and one bug-fix line under `[Unreleased]` in `CHANGELOG.md`; verify each is a single line

## 3. Integration

- [x] 3.1 Run `./mvnw spotless:apply` and `./mvnw clean verify`; verify the build and coverage checks pass
