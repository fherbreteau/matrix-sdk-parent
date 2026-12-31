# Exception hierarchy

How the SDK reports failures: communication with the server, error responses of the homeserver, unsupported features, and blocking serialization or parsing problems.

Status: **accepted**, implemented.

## Decisions

1. **Who throws what.**
   - The `Transport` returns every HTTP response, whatever its status. It only throws when it cannot communicate with the server (connection, timeout, I/O).
   - `matrix-core` handles the error responses: it decodes the body of a response with a status >= 400 through the `JsonCodec` and throws the matching exception. The error body (`errcode`, `error`, `retry_after_ms`, `soft_logout`, other fields) is an `internal` type of `matrix-core`, not public model ([extension-api.md](extension-api.md#problem)).
   - The `JsonCodec` throws when serialization or parsing cannot go on (blocking cases only).
2. **`MatrixException` is the common base, with an `errcode` and an `error`, without HTTP status.** Every exception of the SDK extends it, so an application can catch everything with one type and always read a code and a message.
3. **Error codes.** An exception uses the Matrix code that matches the failure when one exists (for example `M_BAD_JSON` for a value Canonical JSON cannot represent). When no Matrix code fits, it uses a code starting with `SDK_`. The `M_` prefix is reserved for the codes of the specification ([Common error codes](https://spec.matrix.org/v1.19/client-server-api/#common-error-codes)).
4. **The HTTP status is carried by `ResponseMatrixException`**, the intermediate class of the error responses of the homeserver, because only they have one. The exceptions built from a response extend it.
5. **Naming: every exception is named `*MatrixException`**, including the existing `AdditionalAuthenticationRequiredException`, renamed `AdditionalAuthenticationRequiredMatrixException`.
6. **Unsupported feature.** `matrix-core` no longer refuses a feature newer than the server versions: it sends the request and the server error comes back as a `ResponseMatrixException` ([server-version-compatibility.md](server-version-compatibility.md#3-feature-newer-than-the-server-sent-anyway)). There is no exception for features unsupported by the server. Features unsupported by the *room version* are a different case, refused locally with a `RoomUpgradeRequiredMatrixException` ([room-version-features.md](room-version-features.md)).
7. **Blocking cases only.** Situations that the [compatibility rules](server-version-compatibility.md#5-unknown-values-closed-sets-follow-the-specification-open-sets-are-logged) handle without failing (unknown value of an open set, removed element kept, redacted content) are logged, never thrown.

## Hierarchy

Existing classes are in `io.github.fherbreteau.matrix_client.core.exception`.

| Exception | Parent | Thrown by | `errcode` |
|---|---|---|---|
| `MatrixException` | `RuntimeException` | — (base) | — |
| `TransportMatrixException` | `MatrixException` | `Transport`: connection, timeout, I/O failure | `SDK_TRANSPORT` |
| `CodecMatrixException` | `MatrixException` | `JsonCodec`: blocking serialization failure (value Canonical JSON cannot represent) or parsing failure (malformed JSON, missing required field, value outside a closed set) | `M_BAD_JSON` for serialization, `SDK_BAD_RESPONSE` for parsing |
| `RoomUpgradeRequiredMatrixException` | `MatrixException` | `matrix-core`, before sending: operation that the version of the room does not support ([room-version-features.md](room-version-features.md)) | `SDK_ROOM_UPGRADE_REQUIRED` |
| `UnsupportedStreamingMatrixException` | `MatrixException` | `matrix-core`, before sending: streaming media operation with a transport which does not support streaming | `SDK_STREAMING_UNSUPPORTED` |
| `UnsupportedServerMatrixException` | `MatrixException` | `matrix-core`, when the client is built: server below v1.10 | `SDK_UNSUPPORTED_SERVER` |
| `ResponseMatrixException` | `MatrixException` | `matrix-core`: error response of the homeserver; also used for statuses and codes without a dedicated class | `errcode` of the response |
| `InvalidRequestMatrixException` | `ResponseMatrixException` | 400 | from the response |
| `UnauthorizedMatrixException` | `ResponseMatrixException` | 401 | from the response |
| `AdditionalAuthenticationRequiredMatrixException` | `UnauthorizedMatrixException` | 401 with user-interactive authentication flows | from the response |
| `ForbiddenMatrixException` | `ResponseMatrixException` | 403 | from the response |
| `NotFoundMatrixException` | `ResponseMatrixException` | 404 | from the response |
| `RateLimitMatrixException` | `ResponseMatrixException` | 429 | from the response |

## Consequences for the current code

Implemented in `matrix-core`:

- `MatrixException` keeps `code` and `error` and carries no HTTP status; `ResponseMatrixException` carries the HTTP status and is the parent of the response exceptions.
- `AdditionalAuthenticationRequiredException` is renamed `AdditionalAuthenticationRequiredMatrixException`.
- `Transport#execute` documents that it returns error responses instead of throwing, and throws `TransportMatrixException` on communication failures.
- `internal.ErrorHandler` centralizes the mapping of error responses (including login/UIA handling); error responses never produce a `null` result, and an undecodable error body surfaces as a `CodecMatrixException` with the original cause.
- Source and binary incompatible for code that called `getHttpStatus()` on a `MatrixException` or used the old class name: acceptable before the first release.

## Related documents

- [extension-api.md](extension-api.md): mapping of error responses, building block for add-on modules.
- [server-version-compatibility.md](server-version-compatibility.md): server below v1.10, unsupported features, what is logged instead of thrown.
- [event-content-typing.md](event-content-typing.md): Canonical JSON refusal (`M_BAD_JSON`).
- [room-version-features.md](room-version-features.md): local refusal of operations the room version does not support.
- [sync-async-endpoints.md](sync-async-endpoints.md): transport contract changes.
