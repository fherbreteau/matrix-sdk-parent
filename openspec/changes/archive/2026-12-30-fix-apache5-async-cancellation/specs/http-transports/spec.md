## MODIFIED Requirements

### Requirement: Asynchronous request cancellation reaches the active request
Implemented: All supported transport providers MUST perform asynchronous requests without blocking a shared common-pool worker on synchronous network I/O, and MUST propagate caller cancellation to the active underlying request, including a followed redirect, when cancellation is supported.

#### Scenario: Caller cancels an in-flight asynchronous request
- **WHEN** a caller cancels the returned future before the response completes
- **THEN** cancellation is requested for the underlying network operation and the result does not continue to be fully buffered unnecessarily

#### Scenario: Apache asynchronous request is in flight
- **WHEN** a caller starts a buffered asynchronous request through an Apache transport holding an asynchronous client
- **THEN** network I/O proceeds through that non-blocking client rather than `CompletableFuture` common-pool blocking work

#### Scenario: Apache request is cancelled while its connection is being established
- **WHEN** a caller cancels a buffered asynchronous request of an Apache transport built without injected clients, whatever the progress of the connection
- **THEN** the transport closes the connection and does not send the request again

#### Scenario: Apache transport holds only a classic client
- **WHEN** a caller starts an asynchronous request through an Apache transport built from a `CloseableHttpClient` alone
- **THEN** the request runs with that client on a transport-owned virtual thread and cancellation aborts it
