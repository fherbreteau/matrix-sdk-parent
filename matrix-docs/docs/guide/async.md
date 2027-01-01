# Asynchronous calls

The blocking API is the default, and works well with virtual threads. An asynchronous view returns a `CompletableFuture` instead, for applications which must not hold a thread while the homeserver answers.

```java
AsyncMatrixClient async = client.async();

async.profileManagement()
        .getProfile(userId)
        .thenAccept(profile -> show(profile));

async.getRoomById(roomId)
        .sendMessage(transactionId, content)
        .whenComplete((eventId, failure) -> report(eventId, failure));
```

`ApplicationService#async()` gives the same view of an application service. The view shares the connection, the session and the lifecycle of the client it comes from: close the client, not the view. `AsyncMatrixClient#blocking()` returns to the blocking API.

## What is covered

Every operation which calls the homeserver and completes with one result has a variant with the same name and parameters. Operations returning a room give an `AsyncRoomManagement`, and `AsyncApplicationService#login` gives an `AsyncMatrixClient`.

Methods which send nothing, such as `eventMapper()` and `serverVersions()`, are only on the blocking client.

## Errors

A future fails with the same exception type as the blocking method, whether the homeserver answers an error or a local check refuses the operation. Exceptions are not thrown by the call itself.

`whenComplete` and `exceptionally` receive the exception itself on the returned future; `join()` and `get()` wrap it, as for any `CompletableFuture`.

## Cancellation

Cancelling a future cancels the request in flight, through the [HTTP transport](../installation.md). This includes the request reading a room version before an operation which depends on it.

The first login of a session, the token refresh and the reading of the server versions of a virtual user are shared between requests, so cancelling one operation does not cancel them. Cancel the future returned by the SDK: cancelling a future derived from it, with `thenApply` for instance, does not reach the request.

## Threads

A call returns without waiting for the network. The request is prepared on a virtual thread, and the future completes on a thread of the HTTP transport or of the SDK: use the `...Async` methods of `CompletableFuture` with your own executor for long work.

With a JSON codec, a `Transport` or a `MatrixAuthentication` of your own, note that asynchronous calls use them from several threads, and that a `Transport` must implement `executeAsync` without blocking.
