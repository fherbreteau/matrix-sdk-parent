# Design

## Context

See [proposal.md](proposal.md) for motivation. Apache and OkHttp currently buffer response bodies as byte arrays. The Apache async method delegates blocking work to `CompletableFuture.supplyAsync`; OkHttp already uses its native async call but lacks streaming response bodies. The transport lifecycle architecture requires each provider to close owned resources and distinguishes injected provider ownership at the `MatrixClient` boundary.

## Goals / Non-Goals

**Goals:**
- Complete Apache/OkHttp provider lifecycle behavior and align tests with the ownership contract.
- Use native non-blocking Apache async execution with cancellation tied to the request handle.
- Adopt the shared streaming response contract and charset semantics agreed for transports.

**Non-Goals:**
- Change Matrix JSON encoding from UTF-8.
- Add another HTTP client dependency or change the transport provider selection model.
- Follow redirects outside the media endpoints. `/login/sso/redirect` answers for a user agent and is returned to the caller.

## Decisions

1. **Use two explicit ownership boundaries.** `MatrixClient.close()` closes only a service-discovered transport; an explicitly injected transport remains caller-owned. Once any provider is constructed with an HTTP client, constructor injection transfers that client to the transport, and `Transport.close()` closes it. Apply this consistently to JDK, Apache, and OkHttp and document the transfer.
2. **Use Apache's native asynchronous client next to the classic one.** `Apache5HttpTransport` owns a classic client and an asynchronous client: the no-argument constructor creates both, and an additive `(CloseableHttpClient, CloseableHttpAsyncClient)` constructor transfers both. Buffered `executeAsync` uses the asynchronous client and cancels its request handle. The existing `(CloseableHttpClient)` constructor is kept: its asynchronous calls run the classic request on a virtual-thread executor owned by the transport and abort it on cancellation, so the injected proxy, TLS and interceptor configuration is never bypassed. Streaming calls, synchronous or asynchronous, use the classic client the same way, because streams are blocking `InputStream`s. Nothing runs on `ForkJoinPool.commonPool()`. The asynchronous client ships in the `httpclient5` artifact already declared, so no dependency is added.
3. **Add a separate streaming API rather than extending the public `Response` record.** Keep existing buffered `Request`/`Response` constructors and accessors intact. Introduce an additive streaming request/response abstraction for media bodies. Upload `InputStream`s and response `InputStream`s remain owned by the caller; caller closes them. JSON and other small bodies continue through the buffered path.
4. **Use one charset policy across providers.** Matrix JSON stays UTF-8. For other textual media types, use a valid declared charset; preserve raw bytes in buffered mode. If a charset is absent or invalid, decode the text convenience value as UTF-8.
5. **Keep the existing buffered APIs during migration.** Streaming is an explicit separate API and does not change resource ownership of existing buffered responses.
6. **Share the streamed response wrapper through `matrix-core`.** Apache and OkHttp need the same rules (abort on early close, immediate zero-length reads), so they live in a public `transport.ResponseBodyStream` next to `ResponseBodies`, where any provider can reuse them. It is an additive API.
7. **Share one redirect policy through `matrix-core`.** The specification lets a client be redirected (307, 308) on [media download and thumbnail](https://spec.matrix.org/v1.19/client-server-api/#content-repository). The policy already implemented by the JDK provider (`GET` on those paths, statuses 301, 302, 303, 307 and 308, five hops, no `https` to `http`, credentials dropped when the origin changes) moves to a public `transport.MediaRedirects`, used by the three providers, buffered and streaming, synchronous and asynchronous. Cancellation reaches the hop in flight. An injected client configured to follow redirects applies its own rules.

## Risks / Trade-offs

- [Streaming responses can leak connections if not closed] → Document caller ownership and add cleanup tests for normal consumption, exceptions, and cancellation.
- [Apache async API behavior differs from synchronous client behavior] → Add local server tests for headers, status, errors, completion and cancellation; buffered calls of an asynchronous client never bridge to blocking calls (the classic-only and streaming paths do, on virtual threads, as decision 2 states).
- [Injected-client ownership changes the current provider contract] → Apply the same ownership transfer rule to JDK, Apache, and OkHttp, document it prominently, and add tests proving both transport-close and MatrixClient-close boundaries.

## Migration Plan

Add streaming via an additive shared response API where possible, keeping existing buffered methods for compatibility. Update each provider and tests together. Apache async support can be implemented independently but must honor the shared cancellation contract. Verify lifecycle tests with both discovered and explicitly injected transports.
