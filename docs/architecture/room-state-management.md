# Room state management

Keeping a local view of the rooms (current state and message history) on top of the events received from the homeserver.

Status: **scope decided, design deferred**. Room state management is not part of the initial version of the SDK. The design is written when the module is started.

## Decisions

1. **Not in the initial version.** The initial SDK sends requests and returns what the homeserver answers. It does not keep any room state, message history or event cache.
2. **Separate, optional module.** When it is written, room state management goes into a dedicated module (for example `matrix-room-state`), outside `matrix-core` and `matrix-model`. Applications that do not use it never pay for it, and applications that keep their own state (database, existing bot framework) are not forced into the SDK's model.
3. **Documented choices.** The module comes with an architecture note that explains its choices (what is stored, consistency guarantees, memory bounds, persistence), so that users can decide whether it fits their needs or write their own.
4. **Both modes are covered, without assuming they work the same way** (see [below](#why-the-two-modes-differ)).

## Why the two modes differ

| | Regular client (`/sync`) | Application service |
|---|---|---|
| Event source | [`GET /sync`](https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv3sync), called by the SDK (single call or background loop). | [`PUT /_matrix/app/v1/transactions/{txnId}`](https://spec.matrix.org/v1.19/application-service-api/#put_matrixappv1transactionstxnid), pushed by the homeserver to the AS. Received by the bot project, **never by the SDK** ([application-service-mode.md](application-service-mode.md#decisions)). |
| Point of view | One user: the rooms it is a member of, the history it is allowed to see. | Every room the AS is interested in (its namespaces), on behalf of several virtual users at once. |
| Initial state | The first `/sync` (without `since`) returns the state of every joined room. | No snapshot: transactions only carry new events. The state has to be fetched, for example with [`GET /rooms/{roomId}/state`](https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv3roomsroomidstate). |
| Gaps | Explicit: `limited` and `prev_batch` on the timeline; `state` / `state_after` (v1.16) to resynchronise the state. | No gap marker in the transaction. |
| Members | Lazy loading possible (`lazy_load_members` filter), so the member list can be partial. | Not applicable. |

Consequence for the module: it cannot be tied to the `/sync` API of `matrix-core`. It has to accept events from any source: the `/sync` responses produced by the SDK, and the events of the AS transactions handed over by the bot project.

## Points the design will have to cover

Found while studying redacted events for [event-content-typing.md](event-content-typing.md) (question 5). They concern the local state, not the decoding of a single event, so they belong here.

- **Redactions received after the event.** An [`m.room.redaction`](https://spec.matrix.org/v1.19/client-server-api/#mroomredaction) event does not resend the redacted event. A client that keeps events must apply the [redaction algorithm](https://spec.matrix.org/v1.19/rooms/v11/#redactions) itself.
- **Room version.** The keys kept by the redaction algorithm depend on the room version (for example, `m.room.create` keeps only `creator` up to room version 10, and all its keys from room version 11). The target of a redaction is the top-level `redacts` field up to room version 10, and `content.redacts` from room version 11. The module must know the version of each room, given by the `room_version` field of `m.room.create` (default `"1"`).
- **Several virtual users (AS mode).** Whether the module keeps one view per room or one view per virtual user (history visibility, membership differences) is open.
- **Memory bounds and persistence**, thread safety of the views, and how the application is notified of changes (listener, `java.util.concurrent.Flow`).

## Consequences for the current design

- `matrix-core` does not depend on the room state module. The background `/sync` loop stays in `matrix-core` ([ai-review.md](../../ai-review.md#constraints)) and only delivers the responses.
- The module follows the dependency rules of the project: `matrix-core` and `matrix-model`, no third-party library.
- What `matrix-core` must expose for the module to be written outside it (access to the sync loop, event decoding, room version) depends on [extension-api.md](extension-api.md).

## Related documents

- [application-service-mode.md](application-service-mode.md): AS mode, and the homeserver → AS side that stays out of the SDK.
- [sync-async-endpoints.md](sync-async-endpoints.md): the `/sync` loop as a stateful flow.
- [event-content-typing.md](event-content-typing.md): decoding of event contents, including redacted contents.
- [extension-api.md](extension-api.md): what `matrix-core` exposes to modules built on top of it.
