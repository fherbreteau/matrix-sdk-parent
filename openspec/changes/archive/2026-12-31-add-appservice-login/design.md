# Design

## Context

`ApplicationServiceImpl` shares one context between virtual user clients, which use the `as_token`. See [server admin style permissions](https://spec.matrix.org/v1.19/application-service-api/#server-admin-style-permissions).

## Goals / Non-Goals

**Goals:**

- A client indistinguishable from a password login.

**Non-Goals:**

- Caching logged-in clients.

## Decisions

### A method on `ApplicationService`

It alone holds the `as_token`.

### The application owns the returned client

It can log out to revoke the token.

### Compatibility

- Breaks existing code: Only for code implementing `ApplicationService` itself, unless the new method is a default one.
- Breaks serialization: No.
- Breaks binary compatibility: No.
- Could be an extension: No: it needs the `as_token` held by the SDK.

## Risks / Trade-offs

- [Devices accumulate] → the device ID argument lets the application reuse one.
