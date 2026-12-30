# Spec Delta

## ADDED Requirements

### Requirement: Applications can opt into retrying rate-limited requests
For a call the application makes directly, the SDK SHALL retry a request answered with HTTP 429 when the application configured a retry policy, after the delay given by the server, and SHALL NOT retry when no policy is configured. Components that resend on their own, such as a sync loop or a send queue, follow their own rules and MUST NOT be retried by the policy as well.

#### Scenario: Policy is configured
- **WHEN** the server answers 429 with a delay and then succeeds
- **THEN** the SDK waits at least that delay, sends the same request again and returns the success

#### Scenario: Server gives no delay
- **WHEN** the server answers 429 without a usable delay and a policy is configured
- **THEN** the SDK waits an increasing delay, limited by the policy, before it sends the request again

#### Scenario: No policy is configured
- **WHEN** the server answers 429
- **THEN** the SDK throws `RateLimitMatrixException` after one request

### Requirement: Rate-limit retries are bounded and cancellable
A retry policy MUST bound the number of attempts and the longest accepted delay. The SDK MUST surface the rate-limit error when a bound is exceeded, and MUST stop retrying when the caller cancels or closes the client. A token refresh shared between calls is not cancelled with one of them, and MAY still be retried.

#### Scenario: Delay exceeds the bound
- **WHEN** the server asks for a longer delay than the policy accepts
- **THEN** the SDK throws `RateLimitMatrixException` without waiting

#### Scenario: Asynchronous call is cancelled
- **WHEN** the caller cancels the future during the delay
- **THEN** the request of that call is not sent again

### Requirement: Only replayable requests are retried
The SDK MUST NOT retry a request whose body cannot be sent again in full.

#### Scenario: Streamed upload is rate limited
- **WHEN** a request with a one-shot body stream is answered with 429
- **THEN** the SDK surfaces the error without a second request
