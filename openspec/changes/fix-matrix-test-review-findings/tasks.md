# Tasks

## 1. Registry Lifecycle Coordination

- [ ] 1.1 Add an open/closing registry lifecycle state that tracks in-progress acquisitions; verify `closeAll()` rejects acquisitions while closing and reopens after completion.
- [ ] 1.2 Ensure acquisitions already in progress register before shutdown closes all servers, and no server can be inserted after the close snapshot; verify each factory-created server is closed exactly once.
- [ ] 1.3 Add deterministic concurrency tests using latches for acquire/close overlap and concurrent distinct configurations; verify in-progress acquisitions are drained, during-shutdown requests fail, post-close requests succeed, and no server leaks.

## 2. Constructor Failure Cleanup

- [ ] 2.1 Extend guarded initialization to cover container creation and configuration after temp-directory creation; verify factory/configuration failures delete the directory.
- [ ] 2.2 Preserve primary construction/startup exceptions and suppress container-close or directory-delete failures; verify exception cause and suppressed failures.
- [ ] 2.3 Add focused `SynapseContainer` tests for pre-start factory failure, configuration failure, start failure, and user-creation failure; verify no temporary configuration remains.

## 3. Integration Verification

- [ ] 3.1 Run `./mvnw -pl matrix-test test` and verify registry/container lifecycle tests pass under parallel execution.
- [ ] 3.2 Run targeted Javadocs for `matrix-test` and dependencies from a clean state; verify the command reaches the module and report any unrelated upstream tooling failure separately.
