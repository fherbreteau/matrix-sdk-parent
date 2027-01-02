# Authentication

Authentication is configured on `MatrixClientFactory` before building the client. The SDK provides password login, fixed access tokens, [single sign-on](#single-sign-on) and the [OAuth 2.0 API](#oauth-20). `client.getLegacyLogins()` and `client.getAuthMetadata()` tell which ones a homeserver offers.

## Username and password

Configure `.withUsernamePassword(username, password)`. Pass `true` as the third argument to enable refreshable authentication when the homeserver supports refresh tokens:

```java
MatrixClient client = MatrixClientFactory.factory("https://matrix.example.org")
        .withUsernamePassword("alice", password, true)
        .build();
```

## Existing access token

Use `.withAccessToken(userId, accessToken)` when your application has already obtained the token. Supply the Matrix user ID associated with that token. Treat both values as sensitive and keep them out of logs and source control.

## Single sign-on

Single sign-on is part of the legacy authentication API. Ask for the redirect address, open it in the browser of the user, and pass the `loginToken` of the callback to the factory. The SDK neither opens the browser nor receives the callback: your application does both.

```java
MatrixClientFactory factory = MatrixClientFactory.factory("https://matrix.example.org");
URI address = factory.ssoRedirectUri(URI.create("http://127.0.0.1:8765/callback"), null);
// Open the address, then read the loginToken parameter of the callback
MatrixClient client = factory.withLoginToken(loginToken).build();
```

The second argument of `ssoRedirectUri` is the `id` of an identity provider of the `m.login.sso` flow. A login token works once and expires quickly, so `build()` exchanges it immediately.

Do not keep the homeserver address in the callback address or anywhere another process can change it, and add an unguessable value to the callback address to reject callbacks you did not start.

## OAuth 2.0

Homeservers without the legacy authentication API use the OAuth 2.0 API (Matrix v1.15). `oauth2Login()` reads the metadata of the authorization server. Register your application, then use one of the two grants.

```java
OAuth2Login login = MatrixClientFactory.factory("https://matrix.example.org").oauth2Login();
String clientId = login.register(new ClientRegistrationRequest(OAuthApplicationType.NATIVE, "My application",
        URI.create("https://app.example.org"), List.of("authorization_code", "refresh_token"), null, null,
        List.of(URI.create("http://127.0.0.1/callback")), List.of("code"), "none", null, null)).clientId();
```

The specification asks clients to register again before each sign-in.

### Authorization code grant

The SDK adds the PKCE challenge and the `state`, and checks the `state` of the callback before requesting a token. Keep the pending authorization in memory until the browser comes back.

```java
PendingAuthorization pending = login.startAuthorization(clientId, URI.create("http://127.0.0.1:8765/callback"));
// Open pending.authorizationUri(), then receive the callback
MatrixClient client = login.completeAuthorization(pending, callback);
```

The response is read from the fragment of the callback for an `https` address of a remote host, and from its query otherwise.

### Device authorization grant

For a device without a browser (Matrix v1.18), show the address and the code to the user, then wait:

```java
DeviceAuthorization device = login.startDeviceAuthorization(clientId, null);
show(device.response().verificationUri(), device.response().userCode());
CompletableFuture<MatrixClient> client = login.completeDeviceAuthorization(device);
```

The SDK polls no faster than the server asks. The future fails with the code `access_denied` or `expired_token`; cancel it to stop polling.

### OAuth 2.0 sessions

The client refreshes its access token when the homeserver answers `M_UNKNOWN_TOKEN`, and `logout()` revokes the tokens. `logoutAllDevices()` throws `UnsupportedOperationException`, as such a client must not use the legacy logout endpoints. Tokens are only kept in memory: a new process has to sign in again.

## Session lifetime

`client.logout()` ends the current session on the homeserver. `client.logoutAllDevices()` ends all sessions. Closing the `MatrixClient` releases local resources but should not be treated as a server-side logout.

## User-Interactive Authentication

Some operations, such as deleting a device, changing the password or registering an account, make the homeserver ask the user to authenticate again ([User-Interactive Authentication](https://spec.matrix.org/v1.19/client-server-api/#user-interactive-authentication-api)). `InteractiveAuthentication` drives these exchanges and keeps the server session. Give it the operation as a function of its `AuthenticationData`:

```java
InteractiveAuthentication<Void> flow = InteractiveAuthentication.startAction(client,
        auth -> client.deviceManagement().deleteDevice(deviceId, auth));

if (!flow.isComplete()) {
    // flow.flows() lists the accepted combinations of stages, flow.params() their parameters.
    flow.submit("m.login.password",
            Map.of("identifier", Map.of("type", "m.id.user", "user", username), "password", password));
}
```

Use `start` for an operation with a result, then read it with `result()`:

```java
InteractiveAuthentication<RegisterResponse> flow = InteractiveAuthentication.start(client,
        auth -> client.userManagement().registerUser(
                new RegisterRequest(auth, null, null, null, password, null, null, username)));
```

- `submit` returns `true` once the server accepts the operation. It returns `false` when more is required, including after a failed stage, which `errorCode()` and `errorMessage()` describe.
- For a stage your application cannot complete itself, open `fallbackUri(type)` in a browser and call `acknowledge()` once the user is done. Homeservers do not provide a fallback page for every type: Synapse has none for `m.login.password`.
- Any error unrelated to authentication is thrown as usual; the flow can still be used.
- If the server asks for authentication again without an error or a completed stage, `submit` throws `AdditionalAuthenticationRequiredMatrixException`. Check that the function passes its argument to the operation.

The calls block. Homeservers using the OAuth 2.0 API do not use this authentication.

## Application services

An application service logs a user of its namespaces in with `ApplicationService#login`; see [application services](application-service.md).
