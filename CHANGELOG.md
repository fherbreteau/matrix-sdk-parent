# Changelog

All notable changes to this project will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.0.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

Each entry is a single line: the *Prepare Release* workflow (`.github/scripts/prepare_changelog.py`) only keeps the first line of a bullet when it merges the release candidate sections.

## [Unreleased]

### ⚠️ Breaking changes

- **Exceptions**: `MatrixException` now carries only the error code and message; the HTTP status moved to `ResponseMatrixException`, and `AdditionalAuthenticationRequiredException` was renamed `AdditionalAuthenticationRequiredMatrixException` (pre-release break, see `docs/architecture/exceptions.md`)
- **HTTP transports**: Closing `OkHttpTransport` or `Apache5HttpTransport` now also closes an injected client, which must no longer be shared beyond the transport
- **Server versions**: Building a client now sends `GET /_matrix/client/versions` and refuses servers below v1.10; `MatrixClient` gains `serverVersions()`
- **Encryption**: `uploadSignatures` now takes `Signed` objects and returns `SignatureUploadFailure` values, and `sendToDevice` takes `EventContent` values matching the requested event type

### 🚀 Features

- **Interactive authentication**: `InteractiveAuthentication` drives User-Interactive Authentication over any operation accepting `AuthenticationData`, and `MatrixClient#authenticationFallbackUri` gives the web fallback address of a stage
- **Asynchronous API**: `MatrixClient#async()` and `ApplicationService#async()` give a `CompletableFuture` variant of every operation with one result, with the same errors and with cancellation of the request in flight
- **Virtual user server versions**: A virtual user client of an application service reads the server versions and unstable features of its user on first need, instead of using those of the application service
- **Application service login**: `ApplicationService#login` logs a user of the namespaces in with `m.login.application_service` and returns a regular client with its own session
- **Sign-in**: Single sign-on (`MatrixClientFactory#ssoRedirectUri`, `withLoginToken`) and the OAuth 2.0 API (`oauth2Login`: client registration, authorization code grant with PKCE, device authorization grant, token refresh and revocation)
- **HTTP transports**: `OkHttpTransport` keeps the `Content-Type` header of a text body instead of replacing it with `application/json`
- **Media streaming**: `MediaManagement` uploads from an `InputStream` and returns downloads and thumbnails as a closeable `MediaDownload`, with the `timeout_ms` parameter
- **Rate limiting**: `MatrixClientFactory#retryPolicy` opts into sending requests answered with HTTP 429 again, within a bounded number of attempts and delay
- **Release**: GitHub releases also attach the jars of the HTTP transports and JSON codecs
- **Snapshots**: Each successful build of `main` publishes its snapshot, with source and Javadoc jars, to the GitHub Packages Maven registry
- **Application service mode**: `MatrixClientFactory#applicationService` acts for several virtual users over one connection, with user registration, ping, room directory publication and event timestamps; `RoomManagement` gains timestamped send methods, and `JsonCodec` and `Transport` implementations must be thread-safe

- **Compatibility**: Older servers are supported with the `/_matrix/media/v3` fallback and `server_name` on join and knock, and newer or unknown elements are logged
- **Rooms**: Operations that the version of a room does not support (knocking, join rules, additional creators) are refused with `RoomUpgradeRequiredMatrixException`, which gives the room, version and feature
- **Rooms**: `RoomManagement.sendEvent` sends a timeline event of any type, including custom and unregistered ones
- **HTTP transports**: Media download and thumbnail redirects are followed by the Apache HttpClient 5 and OkHttp providers too, with the policy shared as `MediaRedirects` in `matrix-core`
- **HTTP transports**: Streaming, resource release on close and native asynchronous calls in the Apache HttpClient 5 and OkHttp providers, with a new `Apache5HttpTransport(CloseableHttpClient, CloseableHttpAsyncClient)` constructor and `ResponseBodyStream` helper in `matrix-core`
- **HTTP transports**: Optional streaming of request and response bodies (JDK provider), safe media redirects and request cancellation in the JDK provider, shared charset rules, and `null` binary body for statuses that forbid one
- **JSON codecs**: Timestamps of records are serialized as epoch milliseconds instead of ISO-8601 strings, and enums without a `ProtocolEnumValue` wire value are rejected
- **JSON codecs**: Fractional or oversized push values in records and huge exponents are now rejected, numbers are read as timestamps only in record components, generic arrays get the requested component type and collection implementation classes are rejected
- **JSON codecs**: New `AbstractNeutralJsonCodec` base class in `matrix-core` shares the SPI overloads and type binding between the Jackson 2, Jackson 3, Gson and JSON-B codecs
- **JSON codecs**: Shared strict Canonical JSON mode with negative-zero rejection, explicit `ProtocolEnumValue.wireValue()` enum encoding, declared-property tracking for extra-property capture, exact integral range validation, schema-scoped scalar-record and timestamp conversion, explicit rejection of unsupported parameterized types, and extended shared codec TCK (see `openspec/changes/archive/2026-12-25-fix-matrix-json-jackson2-review-findings`)
- **JSON codecs**: Behavioral parity across all four providers (Jackson 2/3, Gson, JSON-B) through the shared `ModelJsonMapper`: identifier scalars, exceptional wire names, extra-property capture, exact enum wire tokens, strict Boolean null semantics, null-preserving recursively immutable raw trees and model collections (see `openspec/changes/archive/2026-12-24-fix-json-codec-provider-review-findings`)
- **Data model**: Records of the Matrix Client-Server API v1.19 in `matrix-model` — identifiers, request and response bodies grouped by feature of the specification, event envelopes and the contents of the events of the specification
- **Client**: Synchronous `MatrixClient` built by `MatrixClientFactory`, with server discovery, fixed-token and login authentication with token refresh, and the `JsonCodec` and `HttpTransport` service interfaces

### 🐛 Bug Fixes

- **Interactive authentication**: An error without authentication flows (expired token, plain `M_FORBIDDEN`) on an operation accepting authentication data is reported as its matching exception instead of a decoding failure
- **Token refresh**: A refused access token is reported as `M_UNKNOWN_TOKEN` when the homeserver issued no refresh token, instead of the error of a refresh request without one
- **Push rules**: Retrieving all push rules no longer fails as an unrecognised request, the trailing slash of the endpoint path being kept
- **JSON codecs**: Push actions, push values, call versions and identity server URLs are now written in their Matrix form, push actions can be read, and the historical `dont_notify` and `coalesce` actions are ignored, which makes push rules usable
- **JSON codecs**: Unset fields of requests and event contents are now omitted instead of written as `null`, which homeservers rejected on room creation and registration, and explicit `null` values are no longer written as `{}`
- **HTTP transports**: Cancelling an asynchronous call of `Apache5HttpTransport` could be ignored when issued while the connection was being established (injected asynchronous clients keep this HttpClient limitation)
- **JSON codecs**: Components standing for `m.` keys (mentions, relations, new content, topic, time zone, capabilities, room summary…) are now read and written under their specified names, and omitted when absent
- **JSON codecs**: Identifier, key identifier and algorithm map keys, unsigned and signed one-time keys and unknown event contents are now written and read in their Matrix form, which makes key upload, query and claim, signature upload and to-device sending usable, and typed event contents keyed by key identifiers (such as `m.key.verification.mac`) are no longer returned as unknown
- **Test utilities**: The `synapse-integration` Maven profile runs the Synapse integration tests again instead of silently skipping them
- **Test utilities**: Shared Synapse servers can no longer be acquired or left running while the registry shuts down, and a failed server start no longer leaves temporary configuration files behind
- **Rate limiting**: A very large `Retry-After` value now saturates instead of failing or overflowing, and a negative `retry_after_ms` is reported as a `CodecMatrixException`

### 📚 Documentation

- **Community**: Add contributing guidelines, a code of conduct and a security policy, and require the implementation of a change to be verified before it is archived
- **Architecture decisions**: Event content typing, server and room version compatibility, exception hierarchy, application service mode, extension API and room state management, in `docs/architecture/`
- **Project site**: Skeleton of the user documentation, published on GitHub Pages from `matrix-docs`
- **User guides**: Custom event content guide rewritten by kind of type, and new guide on features not yet in the specification

### 🔧 Build System

- **Continuous integration**: GitHub Actions build on JDK 21 and 25 with a Javadoc check, SonarCloud analysis with JaCoCo coverage, CodeQL and Trivy security scanning, and Dependabot updates
- **Release**: Two-step release to Maven Central — *Prepare Release* updates the changelog and the version and pushes the tag, *Release* builds the tag and publishes the model, core, HTTP transports and JSON codecs, not the internal test modules
