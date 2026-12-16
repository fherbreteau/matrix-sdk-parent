# Code review: `matrix-test`

Scope: first-party test-support implementation under `src/main/java`, including the JUnit extension, shared Synapse registry, container lifecycle, and generated Synapse configuration. `matrix-tck` has no `src/main` implementation source, and `matrix-docs` has no Maven module or `src/main` implementation code; neither warrants a code review. This is test infrastructure, not a homeserver-facing Matrix SDK operation, so no Matrix protocol findings apply.

## Findings

### 1. Closing the registry can race with server acquisition

- **Location:** [MatrixServerRegistry.java:34](/Users/fherbreteau/Projects/Personal/matrix-sdk-parent/matrix-test/src/main/java/io/github/fherbreteau/matrix_client/test/internal/MatrixServerRegistry.java:34), [MatrixServerRegistry.java:53](/Users/fherbreteau/Projects/Personal/matrix-sdk-parent/matrix-test/src/main/java/io/github/fherbreteau/matrix_client/test/internal/MatrixServerRegistry.java:53)
- **Category:** Thread safety issues
- **Severity:** Major
- **Scenario:** JUnit parallel execution calls `acquire` while the launcher/test-plan listener calls `closeAll`. `closeAll` can close a server and then clear the map after a concurrent acquisition has reused that server, or clear a newly inserted server without closing it. The acquiring test can receive a stopped server, or a container can remain running after registry cleanup.
- **Fix direction:** Coordinate registry acquisition and shutdown under a lifecycle protocol (for example, a lock/state transition) so no acquisition overlaps closing/clearing. Add a concurrent acquire/close test that verifies every returned server is live or deterministically rejected and every created server is eventually closed.

### 2. Server construction failure can leave its temporary configuration directory behind

- **Location:** [SynapseContainer.java:168](/Users/fherbreteau/Projects/Personal/matrix-sdk-parent/matrix-test/src/main/java/io/github/fherbreteau/matrix_client/test/internal/SynapseContainer.java:168), [SynapseContainer.java:181](/Users/fherbreteau/Projects/Personal/matrix-sdk-parent/matrix-test/src/main/java/io/github/fherbreteau/matrix_client/test/internal/SynapseContainer.java:181)
- **Category:** Memory consumption issues
- **Severity:** Minor
- **Scenario:** Configuration generation succeeds, then `containerFactory.create(...)` or container configuration (before the `try` beginning at line 181) throws. The constructor never reaches its cleanup path, leaving the per-server temporary directory, application-service registration files, and homeserver configuration on disk. Repeated failing test starts accumulate files and can retain the generated registration secret.
- **Fix direction:** Ensure the temporary directory is deleted on every unsuccessful constructor exit, including failures during container creation/configuration before `start()`. Keep cleanup exceptions suppressed onto the original failure as the current start-failure path does.

## Javadoc validation

Ran `./mvnw -B -ntp -pl matrix-test -am compile javadoc:javadoc`. The reactor stopped in `matrix-model` before reaching `matrix-test`: Javadoc failed with `Unable to compute stale date: .../matrix-model/target/reports/apidocs/options`. Therefore Javadoc generation for the Java-bearing support module did not complete, and a zero-warning result cannot be confirmed. No source-level Javadoc warning was reported before that tool failure.
