# HTTP transport contract

Status: implemented for the buffered contract (all providers) and for streaming and redirects (JDK provider only)

This page complements [HTTP transport resource lifecycle](transport-resource-lifecycle.md).

## Provider support

| Behavior | JDK | OkHttp | Apache HttpClient 5 |
|---|---|---|---|
| Body presence and charset rules | yes | yes | yes |
| Streaming request and response bodies | yes | no | no |
| Media redirects | yes | no, 3xx returned | no, 3xx returned |
| Asynchronous cancellation reaches the request | yes | yes | no, the blocking request keeps running |

The redirect row describes the clients built by the no-argument constructors. An injected client keeps its own configuration.

## Body presence

- `Response.binaryBody()` is `null` when the status forbids a body (1xx, 204, 304).
- Otherwise it is at least an empty array. A response with `Content-Length: 0` and a response without any length information are not distinguished.
- `Response.body()` is `null` when the body is absent, empty or not textual.

## Charset

`ResponseBodies.text` is shared by the providers:

- JSON (`application/json`, `+json`) is always decoded as UTF-8, as required by the [Matrix API standards](https://spec.matrix.org/v1.19/client-server-api/#api-standards).
- Other textual media types use their declared charset, or UTF-8 when it is absent, invalid or unsupported.
- Without a media type, the body is text only if it is valid UTF-8.
- The raw bytes stay available in `binaryBody()`.

## Streaming

`Transport.executeStreaming` and `executeStreamingAsync` are optional: check `supportsStreaming()`, otherwise they throw `UnsupportedOperationException`. The buffered `Request` and `Response` records are unchanged, so existing providers stay source and binary compatible.

- The caller owns the request stream. The transport reads it once and never closes it. A request with a body cannot be sent twice.
- A `contentLength` of `-1` means unknown; `0` sends no body.
- The caller owns the response and must close it. Closing it early abandons the transfer. Close every response before closing the transport: `HttpClient.close()` waits for unfinished exchanges.
- Cancelling the future returned by `executeStreamingAsync` cancels the request before the response is delivered. Afterwards, close the response.

Limitation: `MatrixClient` media operations still use buffered responses, which hold the whole body in memory. Streaming is only available through a `Transport`.

## Redirects (JDK provider)

The [media repository](https://spec.matrix.org/v1.19/client-server-api/#content-repository) may answer downloads and thumbnails with a redirect.

- Followed: `GET` requests whose path is a media `download` or `thumbnail` endpoint, on status 301, 302, 303, 307 or 308, at most five hops.
- `Authorization`, `Cookie` and `Proxy-Authorization` are dropped as soon as the scheme, host or port changes, and are not restored on later hops.
- Not followed, the 3xx response being returned: other methods or paths, `https` to `http`, non-HTTP or invalid locations, and hops beyond the limit.
- An injected `HttpClient` configured to follow redirects applies its own rules instead, including for credentials.

## Cancellation (JDK provider)

Cancelling the future returned by `executeAsync` or `executeStreamingAsync` cancels the request in flight, including a followed redirect.
