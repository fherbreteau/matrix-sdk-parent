## 1. Serialization

- [x] 1.1 Add codec contract tests in `matrix-tck` for the four spec scenarios and application records; update the test that expects `"submit_url": null`; check they fail.
- [x] 1.2 Omit unset SDK record components in `ModelJsonMapper`, keep `SetPusherRequest.kind`, write the explicit-null values as `null`.

## 2. Workarounds

- [x] 2.1 Send a `RegisterRequest` in `ApplicationServiceImpl#registerUser`.
- [x] 2.2 Create rooms through the SDK in `VersionCompatibilityScenarios`, and register a user through `MatrixClient` against Synapse.

## 3. Verification and documentation

- [x] 3.1 Update `shared-json-model-mapping.md` and `CHANGELOG.md`.
- [x] 3.2 Run `./mvnw clean verify`, the Javadoc check and `./mvnw -pl matrix-test -am -P synapse-integration test`.
