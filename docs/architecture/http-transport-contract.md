# HTTP transport contract

Status: implemented by all providers

This page complements [HTTP transport resource lifecycle](transport-resource-lifecycle.md).

## Provider support

| Behavior | JDK | OkHttp | Apache HttpClient 5 |
|---|---|---|---|
| Body presence and charset rules | yes | yes | yes |
| Streaming request and response bodies | yes | yes | yes |
| Media redirects | yes | yes | yes |
| Asynchronous cancellation reaches the request | yes | yes | yes |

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
- A `contentLength` of `-1` means unknown; `0` sends an empty body. A stream shorter than its declared length fails the request.
- `OkHttpTransport` rejects a body on a `GET` request.
- The caller owns the response and must close it. Closing it early abandons the transfer. Close every response before closing the transport: `HttpClient.close()` waits for unfinished exchanges.
- Cancelling the future returned by `executeStreamingAsync` cancels the request before the response is delivered. Afterwards, close the response.
- Providers whose client needs an abort to abandon a transfer wrap the body in `ResponseBodyStream`, which also makes zero-length reads return immediately.
- Known limitation of `Apache5HttpTransport`: HttpClient aborts a connection with `SO_LINGER` 0. When an upload is cancelled while data is being sent at full speed, the client releases its resources but the server may not be told, and then waits until its own timeout (reproduced with HttpClient 5 alone, on macOS loopback).
- Cancellation and closing abort the local transfer. An upload blocked reading the caller's stream stops only once that read returns.

`MediaManagement` streams media through these methods (`downloadStream`, `thumbnailStream` and the `upload` methods taking an `InputStream`); its other media operations hold the whole body in memory. The decorators of `matrix-core` forward streaming:

- After a 401 `M_UNKNOWN_TOKEN`, the access token is refreshed; only a request without a body is sent again.
- A rate-limited streaming request is not sent again, whatever the retry policy.

## Redirects

The [media repository](https://spec.matrix.org/v1.19/client-server-api/#content-repository) may answer downloads and thumbnails with a redirect.

- Followed: `GET` requests whose path is a media `download` or `thumbnail` endpoint, on status 301, 302, 303, 307 or 308, at most five hops.
- `Authorization`, `Cookie` and `Proxy-Authorization` are dropped as soon as the scheme, host or port changes, and are not restored on later hops.
- Not followed, the 3xx response being returned: other methods or paths, `https` to `http`, non-HTTP or invalid locations, and hops beyond the limit.
- Requests with a body are not resent.
- The policy lives in `MediaRedirects` (`matrix-core`), shared by the providers. Every followed hop goes through the same client, so interceptors of an injected client apply to it, including any that adds credentials.
- An injected client configured to follow redirects applies its own rules instead, including for credentials.
- `/login/sso/redirect` is not followed: it answers for the user's browser.

## Asynchronous execution and cancellation

Cancelling the future returned by `executeAsync` or `executeStreamingAsync` cancels the request in flight, including a redirect followed by the JDK provider. No provider runs a request on `ForkJoinPool.commonPool()`.

`Apache5HttpTransport` holds a classic client and, depending on its constructor, an asynchronous one:

| Constructor | Buffered `executeAsync` | Streaming calls |
|---|---|---|
| no argument, or `(CloseableHttpClient, CloseableHttpAsyncClient)` | asynchronous client | classic client, on a virtual thread when asynchronous |
| `(CloseableHttpClient)` | classic client on a virtual thread | classic client, on a virtual thread when asynchronous |

The asynchronous client built by the transport closes the connection of a cancelled call itself. Known limitation: HttpClient 5.7 can lose a cancellation issued while the connection is being established (the cancel handle of the completed connect replaces the one of the exchange), so with an injected asynchronous client the request may keep running and its response keep accumulating in memory.

When injecting both clients, configure them alike (proxy, TLS, interceptors, redirects). Streaming uses the classic client because the streams are blocking `InputStream`s.
