# Error handling

Request failures and server errors are reported as unchecked exceptions derived from `MatrixException`. Catch the base type to handle SDK and homeserver failures consistently:

```java
try {
    client.getVersions();
} catch (MatrixException exception) {
    System.err.println(exception.getCode() + ": " + exception.getError());
}
```

The exception provides a code and human-readable error; the code may be a Matrix `errcode` or an SDK-specific code. Specialized types distinguish response errors, transport failures, codec failures, authentication requirements, and local room-version restrictions. Do not assume every exception originated in the homeserver.

## Rate limiting

A homeserver's `M_LIMIT_EXCEEDED` response is surfaced as a rate-limit exception with available retry information. The delay asked by the server is given by `RateLimitMatrixException#retryAfterMs()`, `0` when it gives none.

By default nothing is retried. Configure a retry policy to have the SDK send the request again:

```java
MatrixClient client = MatrixClientFactory.factory("https://matrix.example.org")
        .withAccessToken("@alice:example.org", accessToken)
        // Each request is sent at most 3 times, with at most 30 seconds between two attempts.
        .retryPolicy(RetryPolicy.of(3, Duration.ofSeconds(30)))
        .build();
```

The same option applies to `applicationService(asToken)` and to all its clients.

- The SDK waits for the delay given in `retry_after_ms`, or else in the `Retry-After` header. Without a usable delay, it waits one second, doubled after each further attempt and limited to the longest delay of the policy.
- `RateLimitMatrixException` is thrown when the last attempt is refused, or without waiting when the server asks for more than the longest delay.
- Only HTTP 429 is retried: such a request was not processed. A streamed body is never sent again.
- A blocking call waits on its thread. Interrupting the thread, cancelling the future of an asynchronous call, or closing the client or the application service ends the wait.
- The policy also applies to the requests sent while the client is built and for authentication.

## Limitations

The retry policy only covers rate limiting. The SDK does not retry server errors or communication failures: applications should distinguish retryable failures from permanent request or authorization errors, and should avoid automatically replaying non-idempotent operations.
