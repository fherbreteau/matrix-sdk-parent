## Context

`AsyncConnectExec.doProceedToNextHop` calls `operation.setDependency(execRuntime.connectEndpoint(..., callback))`. The callback, run on the I/O reactor, proceeds to the exchange and registers its cancel handle with the same `operation`. If it runs before `connectEndpoint` returns, the calling thread overwrites that handle with the one of the completed connect. Upstream already protects the connection lease against this ordering, not the connect. `master` has the same code at the time of this change.

This was observed on Linux with four CPUs, about once in 600 new JVMs: the client socket stays established and the response keeps accumulating until the reactor thread fails with `OutOfMemoryError`.

## Decision

The client built by the transport gets a first execution interceptor. It stores the `AsyncExecRuntime` of the request in a reference held by the `HttpClientContext` that the transport passes to `execute`. Cancellation cancels the client future as before, then calls `discardEndpoint()` on that runtime. The method is thread safe and does nothing once the connection is released.

## Alternatives

- Send buffered asynchronous calls through the classic client on virtual threads. Its cancellation is reliable, but the default transport would lose HTTP/2 for these calls, and the documented behaviour of the constructors would change.
- Wrap the connection manager to delay the connect callback. There is no way to know when the calling thread has registered its handle.
- Upgrade HttpClient. No release has the fix.

## Risks

- An injected asynchronous client cannot receive the interceptor, so it keeps the upstream behaviour. This is documented.
- Closing the connection could make the retry strategy send the request again. The regression test counts the requests received by the server.
