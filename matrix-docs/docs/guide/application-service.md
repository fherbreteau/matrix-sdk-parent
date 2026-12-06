# Application services

The SDK's scope includes regular Matrix users and application services acting as Client-Server API clients. This is distinct from the Application Service API, where a homeserver calls an application service.

## Current limitation

Application-service mode is incomplete. In particular, login with `m.login.application_service` is deferred, and the behavior of account-management endpoints for application-service clients still needs verification against a reference homeserver. Do not assume that the SDK currently provides a complete application-service authentication or multi-virtual-user workflow.

The general client APIs and supported authentication modes are described in [getting started](getting-started.md) and [authentication](authentication.md).
