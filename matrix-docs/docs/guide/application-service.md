# Application services

The SDK's scope includes regular Matrix users and application services acting as Client-Server API clients. This is distinct from the Application Service API, where a homeserver calls an application service: the SDK does not receive transactions or answer queries of the homeserver.

## Create an application service

```java
try (ApplicationService appService = MatrixClientFactory.factory("https://matrix.example.org")
        .discover(true)
        .applicationService(asToken)) {
    UserId alice = appService.registerUser("_irc_alice");

    MatrixClient aliceClient = appService.client(alice);
    aliceClient.getRoomById(roomId).sendMessage(transactionId, content);
}
```

One `ApplicationService` per registration is enough. It is thread-safe, and all its clients share one HTTP transport, one JSON codec and one discovery. A JSON codec and an HTTP transport given to the factory must be thread-safe.

## Choose an identity

| Call | Acts as |
|---|---|
| `appService.senderClient()` | The `sender_localpart` user of the registration. |
| `appService.client(userId)` | A user of the application service namespaces. |
| `appService.client(userId, deviceId)` | A device of that user (Matrix v1.17). An unknown device is refused with `M_UNKNOWN_DEVICE`. |

Obtaining a client sends no request. The identity of a client never changes, whatever thread or executor uses it.

## Operations of the application service

- `registerUser(localpart)` creates a user without logging it in.
- `ping(appserviceId, transactionId)` asks the homeserver to ping the application service.
- `publishRoom(networkId, roomId, visibility)` lists a room in the directory of a network.

## Log a user in

`login` opens a session for a user of the namespaces and returns a regular client with its own access token:

```java
MatrixClient alice = appService.login(userId, DeviceId.of("BRIDGE"), "Bridge");
alice.syncClient();
alice.logout();
```

The device ID and display name may be `null`. Each login without a device ID creates a new device, so give one to reuse it. The client behaves as after a password login: none of the differences below applies to it, and it cannot set the time of an event. The application owns the session; as with a password login, a request sent after `logout` logs in again.

A homeserver without the legacy authentication API refuses the login with `M_APPSERVICE_LOGIN_UNSUPPORTED`.

## Differences from a regular client

- `sendMessage`, `sendEvent`, `sendRedaction` and `sendState` accept an `Instant` to set the time of the event. A regular client given one throws `IllegalStateException`.
- `syncClient()` throws `IllegalStateException` on the sender client: only virtual users can sync. An application service usually relies on the transactions of the homeserver instead.
- Password change, account deactivation and third-party identifier operations throw `UnsupportedOperationException`. Some homeservers, Synapse included, would not refuse them.
- Listing the rooms shared with another user (`getMutualRooms`) throws `UnsupportedOperationException`: the endpoint uses the `user_id` parameter for the other user.
- Closing a client does nothing; close the application service.

## Limitations

- A virtual user client reads the server versions of its user on first need, with one request which `serverVersions()` may also send. If it fails, for example for a user which is not registered yet, the client uses the versions of the application service and logs a warning.
