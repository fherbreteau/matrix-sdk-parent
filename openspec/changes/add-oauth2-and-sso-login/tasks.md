# Tasks

## 1. Single sign-on

- [x] 1.1 Add the redirect address and token completion; verify address encoding and a login test.

## 2. OAuth 2.0

- [x] 2.1 Add the metadata, registration and token records with `@spec` references; verify codec corpus tests for all four codecs.
- [x] 2.2 Implement registration and the authorization code grant; verify PKCE and `state` tests.
- [x] 2.3 Implement the device grant; verify interval, `slow_down`, denial, expiry and cancellation with a controllable clock.
- [x] 2.4 Implement refresh and revocation in a new authentication provider; verify a concurrency test makes one refresh.

## 3. Documentation

- [x] 3.1 Guide page, AGENTS.md and CHANGELOG; verify `./mvnw clean verify` passes.
- [x] 3.2 Verify both grants by hand against a homeserver with an authorization server and record what was tested in the PR.
- [ ] 3.3 Once the endpoint inventory of `client-server-integration-tests` exists, record the SSO and OAuth 2.0 endpoints in it, as tested or with a reason; verify the default build passes.
