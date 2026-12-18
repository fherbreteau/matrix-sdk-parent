# Tasks

## 1. Exception Types and Response Mapping

- [ ] 1.1 Refactor `MatrixException` to hold code/message without HTTP status and add `ResponseMatrixException`; verify local exceptions have no status while response exceptions retain it.
- [ ] 1.2 Migrate response exception subclasses and rename the UIA exception to `AdditionalAuthenticationRequiredMatrixException`; verify repository references compile and exception inheritance matches the design.
- [ ] 1.3 Centralize homeserver error mapping in core, including login/UIA handling and error-body decode failure behavior; verify 4xx/5xx cases no longer return null and preserve response codes/status.

## 2. Transport and Codec Error Contracts

- [ ] 2.1 Ensure transports return HTTP error responses and wrap communication failures as `TransportMatrixException`; verify local transport tests for statuses, connection errors, and interruption.
- [ ] 2.2 Ensure codecs wrap blocking parse/serialization failures as `CodecMatrixException` with causes and safe messages; verify malformed JSON and invalid serialization cases do not include payload content.
- [ ] 2.3 Update public API Javadocs and exception documentation with code/status semantics and the intentional pre-release compatibility break; verify all public exception elements document the contract.

## 3. Integration Verification

- [ ] 3.1 Run `./mvnw -pl matrix-core -am test` and verify exception mapping tests and upstream tests pass.
- [ ] 3.2 Run transport, codec, and TCK suites; verify all providers conform to the shared exception contract.
- [ ] 3.3 Search for old UIA class and base-class HTTP status usages; verify no stale references remain and migration impact is documented.
