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

A homeserver's `M_LIMIT_EXCEEDED` response is surfaced as a rate-limit exception with available retry information. Respect the indicated delay before retrying. Avoid tight retry loops and apply bounded backoff when the server does not provide a usable delay.

## Limitations

The SDK does not provide a general retry policy. Applications should distinguish retryable transport and rate-limit errors from permanent request or authorization errors, and should avoid automatically replaying non-idempotent operations.
