# Matrix test utilities

## Synapse integration tests

`matrix-test` provides the JUnit 5 `@EnableMatrix` extension for integration tests against a real Synapse homeserver. Tests receive a `MatrixServer` parameter containing the base URI, an automatically created test user's full Matrix ID and password, the user's admin status, and any configured application-service registrations. The user account is created through Synapse's shared-secret registration endpoint after the homeserver becomes ready. Override `testUserLocalpart` or `testUserPassword` to use fixed credentials; otherwise random credentials are generated once per effective configuration and shared with its container. Individual Synapse Client-Server rate limits can be configured independently with `@EnableMatrix.RateLimit`; omitted `perSecond` or `burstCount` fields retain that setting's default from Synapse v1.164.1.


```java
@EnableMatrix(
        image = "matrixdotorg/synapse:v1.164.1",
        userRegistration = true,
        refreshTokens = true,
        rateLimits = {
                @EnableMatrix.RateLimit(name = EnableMatrix.RateLimitName.MESSAGE, perSecond = 0.5, burstCount = 12),
                @EnableMatrix.RateLimit(name = EnableMatrix.RateLimitName.LOGIN_ACCOUNT, burstCount = 8)
        },
        testUserAdmin = true,
        adminsOnlyInvitations = true)
class RegistrationIntegrationTest {
    @Test
    void versionsEndpointIsAvailable(MatrixServer server) {
        URI baseUri = server.baseUri();
    }
}
```

Each exact, normalized configuration shares one container across the JUnit launcher session. Configurations differing in image, refresh-token setting, registration, media-repository setting, any rate-limit entry, admin-only invitations, test-user role or credentials, or appservice credentials receive separate containers. Rate limits are configured independently by Synapse key; each accepts `perSecond` and `burstCount`, and omitted fields inherit that setting's Synapse v1.164.1 default. Only the listed two-parameter limits are exposed; `rc_federation` and media-download size quotas use different schemas and are not currently configurable through this API. Set `adminsOnlyInvitations = true` to enable Synapse's `block_non_admin_invites` option; this restricts invitations to local users and is independent of room creation. All containers are stopped when a test plan finishes and when the launcher session closes; a server requested while they are being stopped is refused with an `IllegalStateException`. A server that fails to start leaves no container or temporary configuration behind. Appservice registration is optional, with a maximum of ten per server. Tokens are part of the configuration key and are never written to logs by this library.

`@EnableMatrix` can also be carried by a composed annotation. With `userRegistration = true` the homeserver accepts registrations without any verification. Use a pinned image tag; `latest` is rejected. Synapse configuration options are intentionally constrained to the options exposed by the extension.

## Running the integration tests

The integration tests require Docker. Run them explicitly with:

```shell
./mvnw -Psynapse-integration -pl matrix-test -am verify
```

The regular `./mvnw clean verify` does not run them. CI runs them in the `integration` job of the *Build* workflow ([details](../docs/ci-and-release.md#synapse-integration-tests)).

## Endpoint coverage

[`coverage/endpoints.txt`](src/test/resources/coverage/endpoints.txt) lists every Client-Server endpoint of the reference specification, one per line: `METHOD PATH STATUS DETAIL`.

| Status | Detail |
|---|---|
| `tested` | the integration test class which must send the request |
| `pending` | why the baseline configuration cannot test it yet |
| `not-testable` | why it cannot be tested |
| `not-implemented` | why the SDK has no operation for it |
| `known-failure` | the defect which makes its test fail |

The default build checks, without Docker, that the file is well formed, that each endpoint referenced by a `@spec` tag of `matrix-core` is listed as implemented, and that each named test class verifies its requests. During an integration run, once every test of a class has passed, the class fails if it did not send one of the endpoints attributed to it. The check is skipped when only some of its tests ran.

## Baseline and fixtures

The endpoint tests share one homeserver, configured by `@BaselineMatrix`: the pinned Synapse release, open registration, refresh tokens, a media repository and relaxed rate limits. A test class takes a `Homeserver` parameter, which registers users and creates clients and rooms through the SDK, with the JDK transport and Jackson 2. `ProviderSmokeSynapseIntegrationTest` runs one short scenario with every transport and codec pair.

## Adding a test

1. Annotate the class with `@BaselineMatrix`, and name it `XxxSynapseIntegrationTest`.
2. Declare other needed features with `@RequiresFeatures`, on the class or on one test: it is skipped when the server does not offer one.
3. Create users, rooms and aliases with unique names (`Homeserver.unique`), and do not assume that the server holds no other data. Do not use raw HTTP or the Synapse admin API.
4. Poll what the server computes in the background with `Homeserver.await`, never with a fixed sleep.
5. Wrap any transport you create with `Homeserver.recording`, so that its requests count.
6. Set the endpoints to `tested` with the class name in the inventory.

When the server refuses a correct request of the SDK, disable the test with the reason and record the endpoint as `known-failure`.
