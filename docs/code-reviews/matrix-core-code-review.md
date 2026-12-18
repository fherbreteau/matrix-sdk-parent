# Code review: `matrix-core`

Scope: all `matrix-core` production implementations, public contracts, and directly relevant architecture documentation. Findings are limited to thread safety, performance, Matrix protocol compliance, future compatibility, memory use, and non-English repository content. Reviewed against Matrix Client-Server API v1.19.

## Findings

### 1. Account-data event content does not request strict Canonical JSON serialization

- **Location:** `matrix-core/src/main/java/io/github/fherbreteau/matrix_client/core/internal/UserDataManagementImpl.java:171` and `:173`
- **Category:** Matrix specification
- **Severity:** Major
- **Scenario:** When a client writes global or room account data through `setAccountData` or `setRoomAccountData`, both unknown and typed event-content values use the ordinary `serialize` overload. Content containing a fractional number or another value forbidden by Matrix Canonical JSON is therefore not rejected before submission. The serializer mode contract already distinguishes ordinary request bodies from strict event contents.
- **Reference:** [Matrix Client-Server API v1.19 — Canonical JSON](https://spec.matrix.org/v1.19/client-server-api/#canonical-json).
- **Fix direction:** Serialize account-data event contents using `JsonSerializationMode.CANONICAL_JSON` for both typed and unknown values, and cover both paths with focused tests.

### 2. Error handler contains non-English comments

- **Location:** `matrix-core/src/main/java/io/github/fherbreteau/matrix_client/core/internal/ErrorHandler.java:104` and `:109`
- **Category:** Non-English content
- **Severity:** Minor
- **Scenario:** The French comments violate the repository's English-only content constraint.
- **Fix direction:** Translate these comments into English without changing behavior.

## Reviewed items not retained as findings

- The earlier `Retry-After` overflow report is outside this review's permitted categories (it is delay parsing correctness, not a demonstrated Matrix protocol violation). No protocol noncompliance is asserted for it here.
- The `JsonCodec` generic-type default explicitly documents and throws `UnsupportedOperationException` when the provider does not support parameterized targets; this is an explicit SPI limitation, not a newly identified defect.
- The lack of a general async management API and background `/sync` loop is already documented as an accepted architecture gap in `docs/architecture/sync-async-endpoints.md`, not a defect discovered by this review.

## Validation

`./mvnw -B -ntp -pl matrix-core,matrix-model -am compile javadoc:javadoc` completed successfully. No Javadoc warnings were emitted.
