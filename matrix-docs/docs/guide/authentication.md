# Authentication

Authentication is configured on `MatrixClientFactory` before building the client. The SDK currently provides password login and fixed access-token authentication.

## Username and password

Configure `.withUsernamePassword(username, password)`. Pass `true` as the third argument to enable refreshable authentication when the homeserver supports refresh tokens:

```java
MatrixClient client = MatrixClientFactory.factory("https://matrix.example.org")
        .withUsernamePassword("alice", password, true)
        .build();
```

## Existing access token

Use `.withAccessToken(userId, accessToken)` when your application has already obtained the token. Supply the Matrix user ID associated with that token. Treat both values as sensitive and keep them out of logs and source control.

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
