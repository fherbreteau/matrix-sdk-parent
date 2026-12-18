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

1. **Use one explicit registry lifecycle state.** An acquisition begun before shutdown must finish creation and register its server before cleanup closes the registry; acquisitions begun after shutdown starts are rejected until the registry is reset for a new JUnit launcher lifecycle. `closeAll` must wait for or account for in-progress creations, then close every registered server. Avoid holding a coarse lock around arbitrary factory/close code if it can deadlock; track in-progress acquisitions and drain them before clearing.
2. **Make cleanup cover the entire post-directory construction path.** Move all operations after `dataDirectory` creation—including container factory creation and configuration—under a guarded initialization path. On any runtime failure, close a container if one was created, then delete the directory.
3. **Preserve primary failures.** If container close or directory deletion also fails, attach those failures as suppressed to the original construction exception. Do not replace the startup/configuration cause with cleanup failure.
4. **Test concurrency deterministically.** Use latches and a controllable test server factory to force acquire/close overlap; assert acquisitions begun before shutdown complete with a live registered server that shutdown closes, acquisitions begun after shutdown are rejected, and every created server is closed exactly once.

## Risks / Trade-offs

- [Holding a lock during server startup can serialize expensive test startup or deadlock] → Track in-progress creations explicitly or constrain lock scope; tests should cover concurrent distinct configurations and shutdown.
- [Close-all semantics may change acquisition behavior after shutdown] → Scope the closed state to the JUnit launcher lifecycle and provide a deterministic test reset hook.
- [Cleanup itself may fail] → Preserve the original exception and attach cleanup exceptions as suppressed for diagnosis.

## Migration Plan

No public API or production SDK behavior changes. Keep the test extension's public acquisition API stable. Update internal registry/container tests and run `matrix-test` tests, including deterministic concurrency and pre-start factory failure cases.
