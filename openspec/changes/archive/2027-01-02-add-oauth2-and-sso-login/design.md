# Design

## Context

`getAuthMetadata` exists; `LoginMatrixAuthentication` already refreshes legacy tokens. See [OAuth 2.0 API](https://spec.matrix.org/v1.19/client-server-api/#oauth-20-api) and [SSO](https://spec.matrix.org/v1.19/client-server-api/#sso-client-login).

## Goals / Non-Goals

**Goals:**

- Sign-in without any third-party OAuth library.

**Non-Goals:**

- Opening a browser or running a callback web server: the application does both.
- OpenID Connect identity claims.

## Decisions

### Two-step authorization code API

The SDK returns an address and an opaque pending state, then takes the callback parameters.

### Form-encoded requests through the existing `Transport`

Bodies are strings with a content type; no SPI change.

### Separate provider from the legacy one

The token endpoints and refresh rules differ.

### Compatibility

- Breaks existing code: No: only new types and methods.
- Breaks serialization: No.
- Breaks binary compatibility: No.
- Could be an extension: An add-on would need the internal refresh and transport chain.

## Risks / Trade-offs

- [Security-sensitive code] → PKCE and `state` mandatory, tokens never logged, dedicated security review.
- [No reference authorization server in the tests] → scripted server tests plus a manual check.

## Open Questions

- Whether the change is delivered in two pull requests (SSO first). It does not affect the requirements.
