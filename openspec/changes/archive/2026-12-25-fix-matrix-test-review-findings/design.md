# Design

## Context

See [proposal.md](proposal.md) for motivation. `MatrixServerRegistry` uses a `ConcurrentHashMap.computeIfAbsent` for acquisition, while `closeAll()` iterates/closes values and clears the map without coordinating with acquisition. `SynapseContainer` creates its configuration directory before container creation/configuration; its current cleanup block starts only around `start()` and user creation.

## Goals / Non-Goals

**Goals:**
- Define an atomic lifecycle boundary between server acquisition and registry shutdown.
- Ensure temporary configuration is removed on every constructor failure after directory creation.
- Preserve the original exception and attach cleanup failures as suppressed exceptions.

**Non-Goals:**
- Change server reuse keys, container configuration semantics, or Testcontainers behavior.
- Add a new test framework or synchronization dependency.

## Decisions

1. **Use an explicit registry lifecycle state with drain-and-reopen semantics.** `closeAll` transitions the registry from open to closing, rejects new acquisitions during that phase, waits for in-progress factory calls to register or fail, closes every registered server, clears the entries, and then reopens the registry for a later JUnit session. Avoid holding a coarse lock around arbitrary factory/close code if it can deadlock; track in-progress acquisitions and drain them before clearing.
2. **Make cleanup cover the entire post-directory construction path.** Guard all operations after `dataDirectory` creation—including container factory creation and configuration. On any runtime failure, close a container if one was created, then delete the directory.
3. **Preserve primary failures.** If container close or directory deletion also fails, attach those failures as suppressed to the original construction exception. Do not replace the startup/configuration cause with cleanup failure.
4. **Test concurrency deterministically.** Use latches and a controllable test server factory to force acquire/close overlap; assert pre-shutdown acquisitions are drained and closed, acquisitions during shutdown are rejected, later acquisitions work after reopening, and every created server is closed exactly once.

5. **Register one future per configuration.** The first acquisition for a configuration registers a `CompletableFuture` and creates the server outside any map or registry lock; later acquisitions wait on that future and receive the same server or the same creation failure. A failed future is removed, so a later acquisition retries. This replaces `ConcurrentHashMap.computeIfAbsent`, which holds a bin lock for the whole container startup and can therefore block the acquisition of an unrelated configuration.
6. **Fail an acquisition that overlaps shutdown.** An acquisition that began before `closeAll()` still completes and registers its server, so that the shutdown closes it, but then throws `IllegalStateException` instead of returning a server that is being closed. The same applies to a caller reusing an existing server while shutdown starts.

## Risks / Trade-offs

- [Holding a lock during server startup can serialize expensive test startup or deadlock] → Track in-progress creations explicitly or constrain lock scope; tests should cover concurrent distinct configurations and shutdown.
- [Close-all semantics may change acquisition behavior after shutdown] → Scope the closed state to the JUnit launcher lifecycle and provide a deterministic test reset hook.
- [Cleanup itself may fail] → Preserve the original exception and attach cleanup exceptions as suppressed for diagnosis.

## Migration Plan

No public API or production SDK behavior changes. Keep the test extension's public acquisition API stable. Update internal registry/container tests and run `matrix-test` tests, including deterministic concurrency and pre-start factory failure cases.
