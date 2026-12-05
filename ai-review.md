
# AI context — Matrix Java SDK

This file is the shared context prompt for every task given to an AI on this repository.

## Project

Matrix Java SDK — a Java client library for the [Matrix Client-Server API](https://spec.matrix.org/v1.19/client-server-api/) (reference version: v1.19).

- `groupId`: `io.github.fherbreteau`
- Root package: `io.github.fherbreteau.matrix_client`
- Open-source project, publicly available.
- Scope: client → homeserver communication only (Client-Server API), for regular users and for application services acting as clients ([application service mode](docs/architecture/application-service-mode.md)). Homeserver → application service communication (Application Service API), Server-Server API and Push Gateway API are out of scope. The Identity Service API is not a priority: if it is ever supported, it goes into separate add-on modules that extend `matrix-core`, `matrix-model` and the JSON codecs with their own parts, never into the existing modules.
- Operations that only work in some room versions (knocking, restricted join rules, additional creators…) are checked against the version of the room and refused locally, with a `WARNING` saying that the room must be upgraded ([room version features](docs/architecture/room-version-features.md)).
- Rooms older than [room version 10](https://spec.matrix.org/v1.19/rooms/v10/) whose power levels are not integers (strings in room versions 1 to 9, floats in room versions 1 to 5) are not supported: their `m.room.power_levels` content is returned as an unknown content ([details](docs/architecture/event-content-typing.md#power-levels-of-rooms-older-than-version-10-not-supported)).
- Room state management (local view of room state and message history) is not part of the initial version. If it is written, it goes into a separate, optional module that is not imposed on applications and documents its architecture choices; it must support both `/sync` and application service mode, which work differently ([room state management](docs/architecture/room-state-management.md)).

## Constraints

- Java code imports every referenced class and interface and uses its simple name; fully qualified type names are allowed only to resolve a name collision. Fully qualified names used as string or other data values are unaffected.
- Java 21+
- Minimal dependencies: `matrix-core` and `matrix-model` depend only on `java.base`, `java.net.http` (and optionally `java.logging`)
- No coupling with Spring
- No coupling with Reactor / RxJava / Netty
- Multi-module architecture
- SPI (`ServiceLoader`) for JSON and HTTP implementations
- Models (`matrix-model`) independent from any serialization technology: no `@JsonProperty`, `@JsonDeserialize`, `@SerializedName`, `@JsonbProperty`… annotations
- Dual synchronous / asynchronous mode:
  - synchronous (blocking) API by default for request/response endpoints, designed for virtual threads
  - asynchronous variant exposed only through JDK abstractions (`CompletableFuture<T>`, `java.util.concurrent.Flow`)
  - `/sync` (long polling) must be able to run as a background loop (`since` handling, reconnection, rate limiting) in addition to the single call
  - no reactive library imposed
- Compliance with the Matrix specification
- Supported homeservers: Matrix specification **v1.10 or later** ([server version compatibility](docs/architecture/server-version-compatibility.md)). Features added after v1.10 are sent even when the server does not advertise their version, with a warning when the server advertises them as pre-stable unstable features (stable identifiers only, never the vendor-prefixed form); the server error, if any, is surfaced, and a parameter newer than the server versions is logged as a warning; elements removed from the specification but needed by older servers are kept and logged; values of a closed set of the specification are Java `enum`s limited to the specified values (a new value needs an SDK update); unknown values of open sets (event types, `errcode`…) are kept, logged, never fatal
- **English only** for everything written in the repository: identifiers, Javadoc, code comments, exception messages, log messages, test names, Markdown files

## Documentation before feature commits

Before committing a feature, verify that all documentation directly related to it is accurate and up to date with the implemented behavior. Read the relevant architecture and user documentation, update it when the feature changes documented behavior or implementation status, and run available documentation checks. Do not describe planned behavior as implemented; clearly distinguish implemented behavior, limitations, and open work.

## The AI must focus on

- future compatibility
- API stability
- performance
- thread safety
- Matrix protocol compliance

## Ignore

- style preferences
- formatting
- minor naming conventions

## Answer rules

- Every finding points to a precise location (`file:line`) and a concrete failure scenario.
- For any protocol question, cite the relevant Matrix specification section (`spec.matrix.org` URL and version).
- Clearly separate what is **certain** from what is **assumed**.
- For any public API change, answer the four compatibility questions:
  1. Does this change break existing code?
  2. Does this change break serialization?
  3. Does this change break binary compatibility?
  4. Could this change have been done through an extension?
- Never suggest a new dependency in `matrix-core` or `matrix-model`.
- Any content written into the repository is in English, whatever the language of the conversation.
