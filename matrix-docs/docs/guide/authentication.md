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

## Limitations

Interactive authentication flows are not exposed as a general-purpose SDK flow yet. Application-service login via `m.login.application_service` is also deferred; see [application services](application-service.md).
