# Spec Delta

## ADDED Requirements

### Requirement: Applications can opt into retrying rate-limited requests
The SDK SHALL retry a request answered with HTTP 429 when the application configured a retry policy, after the delay given by the server, and SHALL NOT retry when no policy is configured.

#### Scenario: Policy is configured
- **WHEN** the server answers 429 with a delay and then succeeds
- **THEN** the SDK waits at least that delay, sends the same request again and returns the success

#### Scenario: No policy is configured
- **WHEN** the server answers 429
- **THEN** the SDK throws `RateLimitMatrixException` after one request

### Requirement: Rate-limit retries are bounded and cancellable
A retry policy MUST bound the number of attempts and the longest accepted delay. The SDK MUST surface the rate-limit error when a bound is exceeded, and MUST stop retrying when the caller cancels or closes the client.

#### Scenario: Delay exceeds the bound
- **WHEN** the server asks for a longer delay than the policy accepts
- **THEN** the SDK throws `RateLimitMatrixException` without waiting

#### Scenario: Asynchronous call is cancelled
- **WHEN** the caller cancels the future during the delay
- **THEN** no further request is sent

### Requirement: Only replayable requests are retried
The SDK MUST NOT retry a request whose body cannot be sent again in full.

#### Scenario: Streamed upload is rate limited
- **WHEN** a request with a one-shot body stream is answered with 429
- **THEN** the SDK surfaces the error without a second request
