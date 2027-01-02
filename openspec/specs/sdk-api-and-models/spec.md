# sdk-api-and-models Specification

## Purpose

Defines the Matrix client API and technology-neutral data models exposed to Java applications using the SDK.

## Requirements

### Requirement: Client applications can compose a Matrix client from pluggable providers
Implemented: The SDK SHALL expose a framework-independent client API with configurable authentication, HTTP transport, and JSON codec. The factory explicitly selects authentication; transport and codec may be explicitly supplied or selected through `ServiceLoader` when exactly one provider is present. Multiple discovered transport or codec providers cause client construction to fail unless one is selected explicitly.

#### Scenario: Application builds a client with one installed transport and codec
- **WHEN** an application configures a homeserver and authentication and exactly one transport and codec provider are discoverable
- **THEN** the SDK can build a client using those providers

#### Scenario: Application selects among multiple transport or codec providers
- **WHEN** multiple transport or codec providers are discoverable
- **THEN** the factory requires the application to select the intended implementation explicitly

### Requirement: Matrix payload models remain independent of serialization libraries
Implemented as a model-layer constraint: `matrix-model` types SHALL not use JSON-library annotations or depend on serialization runtimes. Codecs provide the wire mapping, with the same model wire-name and extra-property behavior across every codec.

#### Scenario: Application uses a model with a supported codec
- **WHEN** an application exchanges a modeled Matrix payload through a codec
- **THEN** the model can be used without serialization-library-specific annotations, subject to the codec's implemented mapping behavior

### Requirement: Event records preserve raw content for on-demand typed conversion
Partially implemented: Event model records SHALL retain event `content` as raw ordered JSON-compatible maps and expose conversion through `EventMapper`. `matrix-core` performs typed conversion on demand; consistent handling of invalid or unknown content and complete model mapping coverage remain incomplete.

#### Scenario: Application reads content from an event
- **WHEN** an application requests typed content using the configured event mapper
- **THEN** known content is converted to its registered model and unknown or unconvertible content is represented as `UnknownEventContent`

### Requirement: Blocking management operations and asynchronous sync are exposed
Implemented: Matrix endpoint management operations SHALL generally be blocking. `Synchronizer` provides a blocking single-call sync and a `CompletableFuture` single-call sync; the transport SPI also exposes asynchronous execution.

#### Scenario: Application invokes asynchronous sync
- **WHEN** an application invokes the asynchronous single-call sync operation
- **THEN** its completion is exposed as a JDK `CompletableFuture`

#### Scenario: Application invokes an asynchronous management operation
- **WHEN** the application calls the asynchronous variant of an operation
- **THEN** the call returns without waiting for the network and the future completes with the result of the blocking form

#### Scenario: Asynchronous operation fails
- **WHEN** the homeserver answers with an error or a local check refuses the operation
- **THEN** the future completes exceptionally with the same exception type as the blocking form

#### Scenario: Application invokes an operation without an asynchronous API
- **WHEN** an operation is a page stream or a flow, or makes no homeserver call
- **THEN** it remains available through its blocking API

#### Scenario: Application cancels
- **WHEN** the application cancels the returned future
- **THEN** cancellation is requested for the request in flight

### Requirement: Background synchronization loop is not yet implemented
Status: planned, not implemented. The SDK MUST eventually provide a managed loop for repeated `/sync` calls, `since`-token progression, reconnection, rate limiting, and shutdown; the current API offers individual sync requests only.

#### Scenario: Application requests background synchronization
- **WHEN** an application looks for a managed background `/sync` loop
- **THEN** the current SDK does not provide one

### Requirement: Recognized model records expose recursively immutable collection values
The SDK MUST defensively copy and recursively expose collection-valued components of SDK model records as immutable lists, sets, and maps at SDK decoding and conversion boundaries. Copies MUST preserve map iteration order and JSON null elements/values.

#### Scenario: SDK decodes a model with mutable nested collection input
- **WHEN** the SDK decodes a recognized SDK or registered add-on model record with mutable nested collections
- **THEN** the returned model exposes an immutable collection graph and later input mutation does not change the returned value

#### Scenario: Model collection contains null values
- **WHEN** a recognized model collection contains null elements or values
- **THEN** its immutable copy preserves those nulls and map iteration order

#### Scenario: Add-on author constructs a record directly
- **WHEN** an add-on event-content record is constructed by its author instead of through an SDK conversion
- **THEN** the SDK does not require its constructor to enforce immutability, although the same defensive copy is recommended

### Requirement: Raw JSON trees and unknown event content are recursively immutable
The SDK MUST expose raw JSON trees and `UnknownEventContent` through recursively immutable maps/lists while preserving insertion order and null values.

#### Scenario: Caller receives unknown event content
- **WHEN** event content cannot be converted to a registered model
- **THEN** the raw unknown content remains ordered, preserves nulls, and rejects mutation

### Requirement: Closed enums expose stable protocol wire values
Every closed model enum MUST have a protocol wire value that is stable and independent of its Java constant name and presentation methods.

#### Scenario: Enum wire value differs from Java name
- **WHEN** a closed enum's protocol token differs from its Java constant name or presentation string
- **THEN** the model exposes the exact stable protocol token for codec use

### Requirement: Public record evolution is compatibility-reviewed
Before a public model record's components change, the SDK MUST assess source, binary, equality, and serialization compatibility and MUST document the chosen evolution strategy.

#### Scenario: Optional field is added to a public record
- **WHEN** a new optional protocol field is considered for an existing public record
- **THEN** the change documents its constructor, accessor, equality, binary, and wire-shape impact and selects a compatible extension strategy

### Requirement: Event models preserve raw ordered content for lazy conversion
Event models MUST retain raw event content as ordered JSON-compatible maps and provide typed content conversion on demand without making response decoding fail for unknown or invalid content.

#### Scenario: Application requests typed content for a registered valid event
- **WHEN** an application requests content conversion for a registered event type with valid content
- **THEN** the event mapper returns the registered model type

#### Scenario: Application requests typed content for unknown or invalid event content
- **WHEN** the event type is unknown or content cannot be mapped to the registered type
- **THEN** the mapper returns an unknown-content value containing the original type and raw content

### Requirement: Event content and raw event trees are recursively immutable
Typed SDK and registered add-on `EventContent` values MUST expose collection components as recursively immutable defensive copies. Raw event trees and `UnknownEventContent` MUST also expose recursively immutable maps/lists while preserving map insertion order and JSON nulls.

#### Scenario: Typed event content includes nested collections
- **WHEN** a registered event is converted from raw content containing nested lists or maps
- **THEN** its typed collection graph is immutable, preserves order and nulls, and is independent from later mutation of source data

#### Scenario: Unknown event content contains nested collections
- **WHEN** content cannot be mapped and is returned as `UnknownEventContent`
- **THEN** the raw map and nested collections are immutable while preserving insertion order and null values

### Requirement: Event type extensions reject duplicate registrations
The SDK MUST allow event type contributions through the documented extension mechanism and MUST reject duplicate event type registrations deterministically.

#### Scenario: Add-on contributes a unique event type
- **WHEN** an add-on registers an event type not already registered
- **THEN** the mapper makes the type available for on-demand conversion

#### Scenario: Add-on contributes a duplicate event type
- **WHEN** a contribution duplicates a built-in or previously registered event type
- **THEN** client construction fails deterministically with the documented SDK error

### Requirement: SDK exceptions expose stable codes and response status at the correct hierarchy level
Every SDK failure MUST be catchable as a `MatrixException` with a code and message; only exceptions representing homeserver HTTP error responses expose an HTTP status through `ResponseMatrixException`.

#### Scenario: Application handles a local SDK failure
- **WHEN** a transport, codec, or locally detected SDK failure is thrown
- **THEN** it is a `MatrixException` with an SDK code and no HTTP status

#### Scenario: Application handles a homeserver error response
- **WHEN** the homeserver returns an error response
- **THEN** core throws a `ResponseMatrixException` subtype carrying the HTTP status and response Matrix code when present

### Requirement: Exception names use the MatrixException suffix
Public SDK exceptions MUST use names ending in `MatrixException`.

#### Scenario: Application references a UIA exception
- **WHEN** a public UIA-required exception is exposed
- **THEN** its name follows the `*MatrixException` convention and retains the response status through the response exception hierarchy

### Requirement: Signature upload exposes typed signed objects and failures
The signature upload operation SHALL accept signed device keys and cross-signing keys, indexed by user ID and then by device ID or cross-signing public key. It SHALL return failures as public model values carrying the Matrix error code and message.

#### Scenario: Application uploads signed keys
- **WHEN** an application uploads a signed device key and a signed cross-signing key
- **THEN** the request body contains each complete signed object under its user ID and identifier

#### Scenario: Homeserver rejects one signature
- **WHEN** the response reports a failure for one signed object
- **THEN** the application reads its error code and message without using an internal SDK type

#### Scenario: Homeserver reports no failures
- **WHEN** the response has no `failures` property
- **THEN** the operation returns an empty map

### Requirement: To-device messages take event contents
The to-device operation SHALL accept one event content per recipient device, including the `*` device ID. It MUST reject, before sending a request, a content whose event type differs from the requested event type.

#### Scenario: Application sends a typed content
- **WHEN** an application sends a room key request content to a device
- **THEN** the request body holds that content under the recipient user ID and device ID

#### Scenario: Content type differs from the requested type
- **WHEN** a content of another event type is passed
- **THEN** the operation fails with an illegal argument error and sends no request

### Requirement: Applications can send timeline events of any type
The SDK MUST let an application send an event content as a timeline event of a room, using the content's event type and a caller-supplied transaction identifier.

#### Scenario: Application sends a custom event
- **WHEN** an application sends a custom content with a transaction identifier
- **THEN** the SDK sends it in canonical JSON to the send endpoint of the room for its event type and returns the event identifier

#### Scenario: Application sends an unregistered raw content
- **WHEN** an application sends an unknown-content value
- **THEN** the request carries its type and its raw content only

#### Scenario: Application passes a state event content
- **WHEN** the content is a state event content
- **THEN** the SDK fails with `IllegalArgumentException` without sending a request

#### Scenario: Homeserver rejects the event
- **WHEN** the homeserver returns an error response
- **THEN** the SDK throws the matching response exception

### Requirement: Application-service clients share infrastructure and retain immutable identities
The SDK MUST allow an application-service owner to create clients for the sender or virtual users while sharing connection infrastructure; each returned client's identity MUST be immutable and independent of thread or executor context.

#### Scenario: Application creates clients for concurrent virtual users
- **WHEN** an application service creates clients for multiple users and uses them concurrently
- **THEN** each request carries only its client's identity while sharing the configured transport, codec, and discovery infrastructure

#### Scenario: Application creates a virtual-user client
- **WHEN** the application requests a client for a user and optional device
- **THEN** client creation performs no network I/O and returns a client with that fixed identity

### Requirement: Application-service operations follow the Client-Server extension rules
The SDK MUST apply application-service identity, registration, ping, directory, timestamp, and endpoint-specific restrictions as defined by the accepted application-service design.

#### Scenario: Virtual-user request is sent
- **WHEN** an application-service client invokes an eligible Client-Server endpoint
- **THEN** the request includes the corresponding `user_id` and optional `device_id` identity parameters

#### Scenario: Application-service client invokes sync as sender
- **WHEN** the sender client without a virtual `user_id` invokes `/sync`
- **THEN** the SDK rejects the call locally before sending a request

#### Scenario: Application service publishes its room directory
- **WHEN** the application service publishes a room with a visibility
- **THEN** the SDK sends the application-service directory endpoint using the configured application-service token

#### Scenario: Application-service client asks for mutual rooms
- **WHEN** an application-service client, sender or virtual user, asks for the rooms shared with another user
- **THEN** the SDK rejects the call locally before sending a request, because the endpoint uses the `user_id` query parameter of identity assertion for the other user

### Requirement: Requests use the specified endpoint path
The SDK MUST send requests to the path the specification gives for the endpoint, including a trailing slash.

#### Scenario: All push rules are retrieved
- **WHEN** an application retrieves the push ruleset
- **THEN** the request path is `/_matrix/client/v3/pushrules/`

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

### Requirement: Applications can transfer media as streams
The client SHALL upload media from a caller stream and return downloads and thumbnails as a closeable stream, without holding the whole body in memory, keeping authentication, identity assertion and the choice between authenticated and deprecated media endpoints.

#### Scenario: Large download
- **WHEN** the application downloads a large file
- **THEN** the content is read incrementally and closing the result releases the connection

#### Scenario: Upload from a stream
- **WHEN** the application uploads a stream with its length
- **THEN** the body is sent once and the caller's stream stays open

#### Scenario: Transport cannot stream
- **WHEN** the configured transport does not support streaming
- **THEN** the operation fails with a documented SDK exception before sending

### Requirement: Downloads can bound the wait for pending media
Download and thumbnail operations SHALL let the application set `timeout_ms`, the time the server waits for media not uploaded yet.

#### Scenario: Media is not uploaded in time
- **WHEN** the server answers 504 `M_NOT_YET_UPLOADED`
- **THEN** the SDK throws a response exception carrying that code

### Requirement: Application services can log in a user of their namespace
The SDK SHALL log a user in with `m.login.application_service`, authenticated by the application service token, and return a client that uses the issued access token without identity assertion.

#### Scenario: Login succeeds
- **WHEN** the application service logs a namespaced user in
- **THEN** the returned client sends requests with the new token and no `user_id` parameter

#### Scenario: Server has no legacy authentication API
- **WHEN** the server answers `M_APPSERVICE_LOGIN_UNSUPPORTED`
- **THEN** the SDK throws a response exception carrying that code

#### Scenario: Returned client is closed
- **WHEN** the application closes it
- **THEN** the shared transport of the application service stays open

### Requirement: Asynchronous variants cover operations with one result
The SDK SHALL provide a `CompletableFuture` variant of every management operation that calls the homeserver and completes with one result, with the same checks and errors. Page streams, authentication flows, the send queue and the sync loop are not such operations. An operation added later MUST come with its variant.

#### Scenario: A new operation has no variant
- **WHEN** an operation with one result is added without its asynchronous variant
- **THEN** the build fails

### Requirement: Applications can drive user-interactive authentication as a flow
The SDK SHALL offer a flow over an operation that accepts authentication data, exposing the offered flows, completed stages and stage parameters, keeping the server `session`, and returning the operation result once the server accepts.

#### Scenario: Server asks for a stage
- **WHEN** the first attempt is answered 401 with flows and a session
- **THEN** the flow exposes them instead of failing

#### Scenario: Stage is submitted
- **WHEN** the application submits the data of the next stage
- **THEN** the operation is sent again with that data and the same session

#### Scenario: Last stage succeeds
- **WHEN** the server accepts the operation
- **THEN** the flow returns its result

#### Scenario: Human completes a stage in a browser
- **WHEN** the application asks for the fallback address of a stage
- **THEN** the SDK returns the `/auth/{authType}/fallback/web` address for the session

#### Scenario: Error unrelated to authentication
- **WHEN** the server answers with another error
- **THEN** the flow propagates the matching exception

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
