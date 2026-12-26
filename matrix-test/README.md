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

The extension requires Docker. Run Docker-backed tests explicitly with:

```shell
./mvnw -pl matrix-test -am -P synapse-integration test
```

The regular `./mvnw clean verify` does not run the Synapse integration test. Use a pinned image tag; `latest` is rejected. Synapse configuration options are intentionally constrained to the options exposed by the extension.
