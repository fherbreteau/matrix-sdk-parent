# Spec Delta

## ADDED Requirements

### Requirement: Applications can sign in through legacy single sign-on
The SDK SHALL build the SSO redirect address, with an optional identity provider, and exchange the returned login token for a client.

#### Scenario: Application starts single sign-on
- **WHEN** it asks for the redirect address with a callback
- **THEN** the SDK returns the homeserver address without sending credentials

#### Scenario: Browser returns
- **WHEN** the application passes the `loginToken`
- **THEN** the SDK logs in with `m.login.token`

### Requirement: Applications can sign in with the OAuth 2.0 API
The SDK SHALL support client registration and the authorization code grant with PKCE from the server metadata, and SHALL verify the returned `state` before exchanging the code.

#### Scenario: Authorization succeeds
- **WHEN** the application passes the callback parameters
- **THEN** the SDK exchanges the code and returns an authenticated client

#### Scenario: State does not match
- **WHEN** the callback `state` differs from the one sent
- **THEN** the SDK fails without requesting a token

### Requirement: The device authorization grant is polled as instructed
For the device authorization grant the SDK MUST poll no faster than the server interval, honour `slow_down`, and stop on denial, expiry or cancellation.

#### Scenario: Server asks to slow down
- **WHEN** polling is answered `slow_down`
- **THEN** the interval is increased before the next request

#### Scenario: Application cancels
- **WHEN** the returned future is cancelled
- **THEN** polling stops

### Requirement: OAuth 2.0 sessions are refreshed and revoked
A client signed in with OAuth 2.0 MUST refresh its access token once for concurrent failures and MUST revoke its tokens on logout.

#### Scenario: Several requests find the token expired
- **WHEN** they are answered `M_UNKNOWN_TOKEN` together
- **THEN** a single refresh is made and the requests are retried

#### Scenario: Application logs out
- **WHEN** logout is called on an OAuth 2.0 client
- **THEN** the tokens are revoked at the authorization server
