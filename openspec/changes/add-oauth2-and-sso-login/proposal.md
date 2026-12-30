# Proposal

## Why

The SDK reads `/auth_metadata` and login flows but cannot sign in through SSO or the OAuth 2.0 API, which homeservers without the legacy authentication API require.

## What Changes

- Add the SSO redirect address and completion with the returned `loginToken`.
- Add OAuth 2.0 client registration, the authorization code grant with PKCE, the device authorization grant, token refresh and revocation.
- Add an authentication provider holding OAuth 2.0 tokens.

## Capabilities

### New Capabilities

None.

### Modified Capabilities

- `sdk-api-and-models`: SSO and OAuth 2.0 sign-in become available

## Impact

- `matrix-core`: `auth` package and a new flow API.
- `matrix-model`: OAuth metadata and token records, using only JDK types.
- PKCE uses `java.security` from `java.base`. No new dependency.
