# Spec Delta

## ADDED Requirements

### Requirement: Applications can run a background synchronization loop
The SDK SHALL provide a loop that calls `/sync` repeatedly with long polling, passes each `next_batch` as the following `since`, and delivers the responses to the application one at a time, in order.

#### Scenario: Loop progresses
- **WHEN** a response is delivered and the listener returns
- **THEN** the next request carries its `next_batch` as `since`

#### Scenario: Application resumes
- **WHEN** the application starts the loop with a stored batch token
- **THEN** the first request carries that token as `since`

#### Scenario: Listener fails
- **WHEN** the listener throws while handling a response
- **THEN** the token does not advance, the failure is reported and the same batch is requested again after a delay

### Requirement: The synchronization loop recovers and stops cleanly
The loop MUST retry communication failures, server errors and rate limiting with a bounded increasing delay, MUST stop on an error that retrying cannot fix, and MUST cancel the request in flight when closed.

#### Scenario: Server is unreachable
- **WHEN** a sync request fails to reach the server
- **THEN** the loop waits and retries with the same `since`

#### Scenario: A retry policy is also configured
- **WHEN** a sync request of the loop is rate limited on a client with a retry policy
- **THEN** only the loop sends it again

#### Scenario: Token is rejected
- **WHEN** the server answers 401 and no refresh is possible
- **THEN** the loop stops and reports the error

#### Scenario: Application closes the loop
- **WHEN** the loop is closed during a long poll
- **THEN** the request is cancelled and no further response is delivered

## REMOVED Requirements

### Requirement: Background synchronization loop is not yet implemented
**Reason**: The loop is implemented by this change.
**Migration**: None; the single-call operations remain.
