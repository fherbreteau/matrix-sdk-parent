# Tasks

## 1. Safe Rate-Limit Delay Handling

- [ ] 1.1 Parse arbitrarily large digit-only `Retry-After` values without `Long.parseLong` overflow and convert seconds using checked/saturating arithmetic; verify parser overflow, multiplication boundary, malformed input, and HTTP-date behavior with focused `ErrorHandler` tests.
- [ ] 1.2 Reject negative Matrix-provided `retry_after_ms` before creating the rate-limit exception; verify negative values fail explicitly and valid boundary values remain unchanged.
- [ ] 1.3 Translate the three French comments in `ErrorHandler` into English; verify the diff contains no behavior changes in this portion.

## 2. Parameterized Codec Compatibility

- [ ] 2.1 Verify each parameterized decoding call site in core against the supported provider contract, including third-party management operations; document the generic-decoding requirement without adding a new SPI capability API unless compatibility tests show the requirement cannot be made clear otherwise.
- [ ] 2.2 Preserve full `TypeRef` information at generic core call sites and retain explicit failure for unsupported providers; verify with a class-only legacy provider that class-based operations work and generic calls fail clearly without raw-type decoding.
- [ ] 2.3 Extend codec TCK/provider tests and provider documentation to cover generic-type correctness and unsupported provider behavior; verify relevant codec module tests and `matrix-tck` tests pass.

## 3. Asynchronous API Architecture Follow-up

- [ ] 3.1 Update `docs/architecture/sync-async-endpoints.md` to clearly state the present implementation and define the design work needed for shared endpoint operations, managed `/sync` lifecycle/cancellation, and uniform async exposure; verify the document does not imply planned behavior is implemented.
- [ ] 3.2 Document the unresolved decisions and required design work for shared endpoint operations and the managed `/sync` lifecycle before any endpoint-specific futures are added; verify the architecture document labels them as open/planned, not accepted or implemented.

## 4. Integration Verification

- [ ] 4.1 Run `./mvnw -pl matrix-core -am test` and verify core plus upstream tests pass.
- [ ] 4.2 Run relevant codec provider and TCK tests after the SPI compatibility updates; verify all supported providers meet the parameterized decoding contract.
- [ ] 4.3 Review the final diff for compatibility, English-only repository content, and documentation accuracy; verify no unrelated changes are included.
