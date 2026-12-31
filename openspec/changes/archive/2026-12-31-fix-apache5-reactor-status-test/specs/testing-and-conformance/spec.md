## ADDED Requirements

### Requirement: Tests do not depend on the scheduling of asynchronous startup
Implemented for the closing of injected Apache clients: a test that checks the state of a component started on another thread MUST first wait for an observable effect of that start.

#### Scenario: Closing injected Apache clients is verified
- **WHEN** the test of closing an Apache transport with injected clients runs
- **THEN** it completes an asynchronous request before checking that the I/O reactor is active, and after two calls to `close()` it checks that both clients are shut down
