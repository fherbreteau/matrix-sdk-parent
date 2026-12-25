# Spec Delta

## ADDED Requirements

### Requirement: Redirect handling protects credentials across authorities
The JDK HTTP transport MUST handle redirects permitted for media responses without forwarding authorization credentials to a different authority unless the caller explicitly authorizes that behavior. This requirement does not cover the OkHttp and Apache HttpClient 5 transports, which return the redirect response to the caller.

#### Scenario: Media response redirects within the same authority
- **WHEN** a media response received by the JDK transport redirects to another resource on the same authority
- **THEN** the transport follows the redirect according to its configured safe policy

#### Scenario: Media response redirects to a different authority
- **WHEN** a media response received by the JDK transport redirects to a different authority
- **THEN** the transport does not forward authorization credentials to that authority by default

### Requirement: Large response bodies have bounded-memory consumption
The transport contract MUST provide a way to consume large response bodies without requiring multiple full-body in-memory copies.

#### Scenario: Caller consumes a large media response
- **WHEN** a caller requests a large media response using the supported streaming or file-backed mode
- **THEN** the transport makes the body available without buffering and duplicating the entire payload in memory

### Requirement: Text body character decoding follows an explicit charset policy
The transport MUST decode Matrix JSON as UTF-8 and MUST apply its documented charset policy to other textual response bodies.

#### Scenario: Non-UTF-8 textual response
- **WHEN** a non-JSON textual response declares a valid supported charset
- **THEN** the text body is decoded using that charset while raw bytes remain available

### Requirement: Asynchronous request cancellation reaches the active request
The transport MUST propagate cancellation of its returned asynchronous operation to the active underlying request when cancellation is supported.

#### Scenario: Caller cancels an in-flight asynchronous request
- **WHEN** a caller cancels the returned future before the response completes
- **THEN** cancellation is requested for the underlying network operation and the result does not continue to be fully buffered unnecessarily

### Requirement: Empty response body presence is represented consistently
The transport contract MUST distinguish an absent response body from a present zero-length binary body when the underlying response handler can distinguish them, or document a uniform normalization when it cannot.

#### Scenario: Response has no body
- **WHEN** the response has no body
- **THEN** the transport represents absence according to the shared nullable body contract

#### Scenario: Response contains a zero-length binary body
- **WHEN** the response contains an explicitly present empty binary body
- **THEN** the transport preserves that distinction where the response API exposes it
