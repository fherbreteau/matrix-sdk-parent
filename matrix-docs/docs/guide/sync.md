# Synchronization

`client.syncClient()` exposes authenticated sync requests and server-side filter operations. The SDK currently supports one sync request at a time; it does not maintain a local room state or run a background polling/reconnection loop.

## One request

```java
SyncResponse response = client.syncClient().syncImmediate(
        null, null, null, nextBatch, null);
String nextBatch = response.nextBatch();
```

Use the returned `next_batch` token as `since` on the next request. For long polling, use the asynchronous `sync(filter, fullState, presence, since, timeoutMillis, useStateAfter)` method, which returns a `CompletableFuture<SyncResponse>`.

`client.async().syncClient()` also returns `syncImmediate`, `registerFilter` and `getFilter` as [futures](async.md).

## Filters

Register a filter with `registerFilter(Filter)` and pass the returned filter ID to subsequent sync calls. `getFilter(filterId)` retrieves a stored filter.

## Limitations and rate limiting

There is no built-in background loop, automatic token persistence, or reconnection policy. The application is responsible for retaining the batch token, scheduling subsequent requests, and handling `MatrixException`. Rate-limited requests are only retried when a [retry policy](errors.md#rate-limiting) is configured.
