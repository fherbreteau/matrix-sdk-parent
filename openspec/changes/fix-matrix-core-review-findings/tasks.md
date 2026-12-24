# Tasks

## 1. Safe Rate-Limit Delay Handling

- [x] 1.1 Parse arbitrarily large digit-only `Retry-After` values without `Long.parseLong` overflow and convert seconds using checked/saturating arithmetic; verify parser overflow, multiplication boundary, malformed input, and HTTP-date behavior with focused `ErrorHandler` tests.
- [x] 1.2 Reject negative Matrix-provided `retry_after_ms` before creating the rate-limit exception; verify negative values fail explicitly and valid boundary values remain unchanged.
- [x] 1.3 Translate the three French comments in `ErrorHandler` into English; verify the diff contains no behavior changes in this portion.

## 2. Parameterized Codec Compatibility

- [x] 2.1 Verify each parameterized decoding call site in core against the supported provider contract, including third-party management operations; document the generic-decoding requirement without adding a new SPI capability API unless compatibility tests show the requirement cannot be made clear otherwise.
- [x] 2.2 Preserve full `TypeRef` information at generic core call sites and retain explicit failure for unsupported providers; verify with a class-only legacy provider that class-based operations work and generic calls fail clearly without raw-type decoding.
- [x] 2.3 Extend codec TCK/provider tests and provider documentation to cover generic-type correctness and unsupported provider behavior; verify relevant codec module tests and `matrix-tck` tests pass.

## 3. Asynchronous API Architecture Follow-up

- [x] 3.1 Update `docs/architecture/sync-async-endpoints.md` to clearly state the present implementation and define the design work needed for shared endpoint operations, managed `/sync` lifecycle/cancellation, and uniform async exposure; verify the document does not imply planned behavior is implemented.
- [x] 3.2 Document the unresolved decisions and required design work for shared endpoint operations and the managed `/sync` lifecycle before any endpoint-specific futures are added; verify the architecture document labels them as open/planned, not accepted or implemented.

## 4. Integration Verification

- [x] 4.1 Run `./mvnw -pl matrix-core -am test` and verify core plus upstream tests pass.
- [x] 4.2 Run relevant codec provider and TCK tests after the SPI compatibility updates; verify all supported providers meet the parameterized decoding contract.
- [x] 4.3 Review the final diff for compatibility, English-only repository content, and documentation accuracy; verify no unrelated changes are included.

## 5. Verification Follow-up

- [x] 5.1 Report a negative `retry_after_ms` as a `CodecMatrixException` (`SDK_BAD_RESPONSE`); verify the exception type and code with an `ErrorHandler` test.
- [x] 5.2 Verify that every third-party lookup requiring parameterized decoding fails explicitly with a class-only codec, without raw-type decoding.
