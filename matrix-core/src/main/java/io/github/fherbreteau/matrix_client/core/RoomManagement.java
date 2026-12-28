package io.github.fherbreteau.matrix_client.core;

import java.time.Instant;
import java.util.List;
import java.util.Map;

import io.github.fherbreteau.matrix_client.core.exception.MatrixException;
import io.github.fherbreteau.matrix_client.core.exception.RoomUpgradeRequiredMatrixException;
import io.github.fherbreteau.matrix_client.core.exception.RateLimitMatrixException;
import io.github.fherbreteau.matrix_client.model.EventId;
import io.github.fherbreteau.matrix_client.model.Membership;
import io.github.fherbreteau.matrix_client.model.RoomAlias;
import io.github.fherbreteau.matrix_client.model.RoomId;
import io.github.fherbreteau.matrix_client.model.room.Direction;
import io.github.fherbreteau.matrix_client.model.room.InitialSyncResponse;
import io.github.fherbreteau.matrix_client.model.room.Visibility;
import io.github.fherbreteau.matrix_client.model.room.membership.RoomMember;
import io.github.fherbreteau.matrix_client.model.room.membership.ThirdPartySigned;
import io.github.fherbreteau.matrix_client.model.room.membership.Invite3pid;
import io.github.fherbreteau.matrix_client.model.UserId;
import io.github.fherbreteau.matrix_client.model.events.ClientEvent;
import io.github.fherbreteau.matrix_client.model.events.EventContent;
import io.github.fherbreteau.matrix_client.model.events.UnknownEventContent;
import io.github.fherbreteau.matrix_client.model.events.message.RoomMessage;
import io.github.fherbreteau.matrix_client.model.events.room.Redaction;
import io.github.fherbreteau.matrix_client.model.events.state.StateEventContent;
import io.github.fherbreteau.matrix_client.model.message.EventContextResponse;
import io.github.fherbreteau.matrix_client.model.message.MessagesResponse;
import io.github.fherbreteau.matrix_client.model.message.TimestampToEventResponse;

/**
 * Provides operations scoped to one room.
 * <p>
 * Methods that issue requests require an access token except for the endpoints whose v1.19 specification says
 * authentication is optional. Homeserver error responses are reported as {@link MatrixException}; rate-limited
 * responses use {@link RateLimitMatrixException} with the server's retry delay.
 */
public interface RoomManagement {

    /**
     * Identifies the room managed by this handle.
     *
     * @return the room identifier
     */
    RoomId roomId();

    /**
     * Associates an alias with this room and publishes it in the homeserver directory.
     *
     * @param roomAlias alias to assign
     * @throws MatrixException      if the homeserver rejects the request
     * @throws NullPointerException if {@code roomAlias} is {@code null}
     * @spec https://spec.matrix.org/v1.19/client-server-api/#put_matrixclientv3directoryroomroomalias PUT
     *       /_matrix/client/v3/directory/room/{roomAlias}
     */
    void setAliasName(RoomAlias roomAlias);

    /**
     * Removes an alias from the homeserver directory.
     *
     * @param roomAlias alias to remove
     * @throws MatrixException      if the homeserver rejects the request
     * @throws NullPointerException if {@code roomAlias} is {@code null}
     * @spec https://spec.matrix.org/v1.19/client-server-api/#delete_matrixclientv3directoryroomroomalias DELETE
     *       /_matrix/client/v3/directory/room/{roomAlias}
     */
    void deleteAlias(RoomAlias roomAlias);

    /**
     * Lists aliases known by the homeserver for this room.
     *
     * @return room aliases
     * @throws MatrixException if the request fails or its response cannot be decoded
     * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv3roomsroomidaliases GET
     *       /_matrix/client/v3/rooms/{roomId}/aliases
     */
    List<RoomAlias> getAliases();

    /**
     * Invites a Matrix user to this room.
     *
     * @param userId user to invite
     * @throws MatrixException      if the homeserver rejects the request
     * @throws NullPointerException if {@code userId} is {@code null}
     * @spec https://spec.matrix.org/v1.19/client-server-api/#post_matrixclientv3roomsroomidinvite POST
     *       /_matrix/client/v3/rooms/{roomId}/invite
     */
    default void invite(UserId userId) {
        invite(userId, null);
    }

    /**
     * Invites a Matrix user to this room, optionally including a reason.
     *
     * @param userId user to invite
     * @param reason optional reason for the invitation
     * @throws MatrixException      if the homeserver rejects the request
     * @throws NullPointerException if {@code userId} is {@code null}
     * @spec https://spec.matrix.org/v1.19/client-server-api/#post_matrixclientv3roomsroomidinvite POST
     *       /_matrix/client/v3/rooms/{roomId}/invite
     */
    void invite(UserId userId, String reason);

    /**
     * Invites a third party to this room using identity-server-signed invitation data.
     *
     * @param invite3pid third-party invitation details
     * @throws MatrixException      if the homeserver rejects the request
     * @throws NullPointerException if {@code invite3pid} is {@code null}
     * @spec https://spec.matrix.org/v1.19/client-server-api/#post_matrixclientv3roomsroomidinvite POST
     *       /_matrix/client/v3/rooms/{roomId}/invite
     */
    void invite(Invite3pid invite3pid);

    /**
     * Joins this room.
     *
     * @throws MatrixException if the homeserver rejects the request
     * @spec https://spec.matrix.org/v1.19/client-server-api/#post_matrixclientv3roomsroomidjoin POST
     *       /_matrix/client/v3/rooms/{roomId}/join
     */
    default void join() {
        join((String) null);
    }

    /**
     * Joins this room, optionally including a reason.
     *
     * @param reason optional reason for joining
     * @throws MatrixException if the homeserver rejects the request
     * @spec https://spec.matrix.org/v1.19/client-server-api/#post_matrixclientv3roomsroomidjoin POST
     *       /_matrix/client/v3/rooms/{roomId}/join
     */
    default void join(String reason) {
        join(reason, null);
    }

    /**
     * Joins this room using signed third-party invite data.
     *
     * @param thirdPartySigned signed third-party invite data
     * @throws MatrixException if the homeserver rejects the request
     * @spec https://spec.matrix.org/v1.19/client-server-api/#post_matrixclientv3roomsroomidjoin POST
     *       /_matrix/client/v3/rooms/{roomId}/join
     */
    default void join(ThirdPartySigned thirdPartySigned) {
        join(null, thirdPartySigned);
    }

    /**
     * Joins this room with an optional reason and signed third-party invite data.
     *
     * @param reason           optional reason for joining
     * @param thirdPartySigned optional signed third-party invite data
     * @throws MatrixException if the homeserver rejects the request
     * @spec https://spec.matrix.org/v1.19/client-server-api/#post_matrixclientv3roomsroomidjoin POST
     *       /_matrix/client/v3/rooms/{roomId}/join
     */
    void join(String reason, ThirdPartySigned thirdPartySigned);

    /**
     * Forgets this room after leaving it.
     *
     * @throws MatrixException if the homeserver rejects the request
     * @spec https://spec.matrix.org/v1.19/client-server-api/#post_matrixclientv3roomsroomidforget POST
     *       /_matrix/client/v3/rooms/{roomId}/forget
     */
    void forget();

    /**
     * Leaves this room.
     *
     * @throws MatrixException if the homeserver rejects the request
     * @spec https://spec.matrix.org/v1.19/client-server-api/#post_matrixclientv3roomsroomidleave POST
     *       /_matrix/client/v3/rooms/{roomId}/leave
     */
    default void leave() {
        leave(null);
    }

    /**
     * Leaves this room, optionally including a reason.
     *
     * @param reason optional reason for leaving
     * @throws MatrixException if the homeserver rejects the request
     * @spec https://spec.matrix.org/v1.19/client-server-api/#post_matrixclientv3roomsroomidleave POST
     *       /_matrix/client/v3/rooms/{roomId}/leave
     */
    void leave(String reason);

    /**
     * Kicks a user from this room.
     *
     * @param userId user to remove
     * @throws MatrixException      if the homeserver rejects the request
     * @throws NullPointerException if {@code userId} is {@code null}
     * @spec https://spec.matrix.org/v1.19/client-server-api/#post_matrixclientv3roomsroomidkick POST
     *       /_matrix/client/v3/rooms/{roomId}/kick
     */
    default void kick(UserId userId) {
        kick(userId, null);
    }

    /**
     * Kicks a user from this room, optionally including a reason.
     *
     * @param userId user to remove
     * @param reason optional reason for the removal
     * @throws MatrixException      if the homeserver rejects the request
     * @throws NullPointerException if {@code userId} is {@code null}
     * @spec https://spec.matrix.org/v1.19/client-server-api/#post_matrixclientv3roomsroomidkick POST
     *       /_matrix/client/v3/rooms/{roomId}/kick
     */
    void kick(UserId userId, String reason);

    /**
     * Bans a user from this room.
     *
     * @param userId user to ban
     * @throws MatrixException      if the homeserver rejects the request
     * @throws NullPointerException if {@code userId} is {@code null}
     * @spec https://spec.matrix.org/v1.19/client-server-api/#post_matrixclientv3roomsroomidban POST
     *       /_matrix/client/v3/rooms/{roomId}/ban
     */
    default void ban(UserId userId) {
        ban(userId, null);
    }

    /**
     * Bans a user from this room, optionally including a reason.
     *
     * @param userId user to ban
     * @param reason optional reason for the ban
     * @throws MatrixException      if the homeserver rejects the request
     * @throws NullPointerException if {@code userId} is {@code null}
     * @spec https://spec.matrix.org/v1.19/client-server-api/#post_matrixclientv3roomsroomidban POST
     *       /_matrix/client/v3/rooms/{roomId}/ban
     */
    void ban(UserId userId, String reason);

    /**
     * Removes a user's ban from this room.
     *
     * @param userId user to unban
     * @throws MatrixException      if the homeserver rejects the request
     * @throws NullPointerException if {@code userId} is {@code null}
     * @spec https://spec.matrix.org/v1.19/client-server-api/#post_matrixclientv3roomsroomidunban POST
     *       /_matrix/client/v3/rooms/{roomId}/unban
     */
    default void unban(UserId userId) {
        unban(userId, null);
    }

    /**
     * Removes a user's ban from this room, optionally including a reason.
     *
     * @param userId user to unban
     * @param reason optional reason for the unban
     * @throws MatrixException      if the homeserver rejects the request
     * @throws NullPointerException if {@code userId} is {@code null}
     * @spec https://spec.matrix.org/v1.19/client-server-api/#post_matrixclientv3roomsroomidunban POST
     *       /_matrix/client/v3/rooms/{roomId}/unban
     */
    void unban(UserId userId, String reason);

    /**
     * Retrieves the room's visibility in the homeserver's published room directory.
     *
     * @return the current directory visibility
     * @throws MatrixException if the request fails or its response cannot be decoded
     * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv3directorylistroomroomid GET
     *       /_matrix/client/v3/directory/list/room/{roomId}
     */
    Visibility getVisibility();

    /**
     * Sets the room's visibility in the homeserver's published room directory.
     *
     * @param visibility visibility to set
     * @throws MatrixException      if the homeserver rejects the request
     * @throws NullPointerException if {@code visibility} is {@code null}
     * @spec https://spec.matrix.org/v1.19/client-server-api/#put_matrixclientv3directorylistroomroomid PUT
     *       /_matrix/client/v3/directory/list/room/{roomId}
     */
    void setVisibility(Visibility visibility);

    /**
     * Upgrades this room to a different room version.
     *
     * @param additionalCreators users to add as creators in the replacement room, or {@code null} if omitted. Added in
     *                               Matrix v1.16.
     * @param newVersion         room version to use for the replacement room
     * @return a management handle for the replacement room
     * @throws RoomUpgradeRequiredMatrixException if additional creators are requested and {@code newVersion} is known
     *                                                not to support them
     * @throws MatrixException                    if the homeserver rejects the request or the response cannot be
     *                                                decoded
     * @spec https://spec.matrix.org/v1.19/client-server-api/#post_matrixclientv3roomsroomidupgrade POST
     *       /_matrix/client/v3/rooms/{roomId}/upgrade
     * @matrix.added v1.16
     */
    RoomManagement upgrade(List<UserId> additionalCreators, String newVersion);

    /**
     * Retrieves an event from this room by its event identifier.
     *
     * @param eventId identifier of the event to retrieve
     * @return the event
     * @throws MatrixException      if the request fails or its response cannot be decoded
     * @throws NullPointerException if {@code eventId} is {@code null}
     * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv3roomsroomideventeventid GET
     *       /_matrix/client/v3/rooms/{roomId}/event/{eventId}
     */
    ClientEvent getEvent(EventId eventId);

    /**
     * Retrieves the currently joined members and their membership details.
     *
     * @return joined members keyed by their user identifiers
     * @throws MatrixException if the request fails or its response cannot be decoded
     * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv3roomsroomidjoined_members GET
     *       /_matrix/client/v3/rooms/{roomId}/joined_members
     */
    Map<UserId, RoomMember> getJoinedMembers();

    /**
     * Retrieves membership events, optionally restricted by pagination token and membership filters.
     *
     * @param at            pagination token at which to retrieve membership state, or {@code null} for the current
     *                          state
     * @param membership    include this membership state, or {@code null} for no inclusion filter
     * @param notMembership exclude this membership state, or {@code null} for no exclusion filter
     * @return membership events matching the filters
     * @throws MatrixException if the request fails or its response cannot be decoded
     * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv3roomsroomidmembers GET
     *       /_matrix/client/v3/rooms/{roomId}/members
     */
    List<ClientEvent> getMembers(String at, Membership membership, Membership notMembership);

    /**
     * Retrieves the current state events for this room.
     *
     * @return current state events
     * @throws MatrixException if the request fails or its response cannot be decoded
     * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv3roomsroomidstate GET
     *       /_matrix/client/v3/rooms/{roomId}/state
     */
    List<ClientEvent> getStates();

    /**
     * Retrieves and maps the content of a state event.
     *
     * @param eventType Matrix event type
     * @param stateKey  state key identifying the state event
     * @return typed state content, or an unknown state-content value when it cannot be mapped
     * @throws MatrixException      if the request fails or its response cannot be decoded
     * @throws NullPointerException if {@code eventType} or {@code stateKey} is {@code null}
     * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv3roomsroomidstateeventtypestatekey GET
     *       /_matrix/client/v3/rooms/{roomId}/state/{eventType}/{stateKey}
     */
    StateEventContent getStateContent(String eventType, String stateKey);

    /**
     * Finds a current state event by type and state key.
     *
     * @param eventType Matrix event type to match
     * @param stateKey  state key to match
     * @return the matching event
     * @throws MatrixException      with code {@code M_NOT_FOUND} if no matching event exists
     * @throws NullPointerException if {@code eventType} or {@code stateKey} is {@code null}
     * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv3roomsroomidstate GET
     *       /_matrix/client/v3/rooms/{roomId}/state
     */
    ClientEvent getStateEvent(String eventType, String stateKey);

    /**
     * Retrieves a page of room events in the requested direction.
     *
     * @param direction direction in which to paginate
     * @param filter    optional JSON-encoded event filter
     * @param from      pagination token from which to continue
     * @param limit     maximum number of events, or {@code null} to leave it unspecified
     * @param to        optional pagination token at which to stop
     * @return the event page and pagination tokens
     * @throws MatrixException      if the request fails or its response cannot be decoded
     * @throws NullPointerException if {@code direction} or {@code from} is {@code null}
     * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv3roomsroomidmessages GET
     *       /_matrix/client/v3/rooms/{roomId}/messages
     */
    MessagesResponse getMessages(Direction direction, String filter, String from, Integer limit, String to);

    /**
     * Finds the event closest to a timestamp in the requested direction.
     *
     * @param direction direction in which to search
     * @param instant   timestamp to search around
     * @return the event identifier and timestamp information
     * @throws MatrixException      if the request fails or its response cannot be decoded
     * @throws NullPointerException if {@code direction} or {@code instant} is {@code null}
     * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv1roomsroomidtimestamp_to_event GET
     *       /_matrix/client/v1/rooms/{roomId}/timestamp_to_event
     */
    TimestampToEventResponse getClosestEventToTimestamp(Direction direction, Instant instant);

    /**
     * Retrieves the deprecated initial room snapshot endpoint.
     *
     * @return the initial room snapshot
     * @throws MatrixException if the request fails or its response cannot be decoded
     * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv3roomsroomidinitialsync GET
     *       /_matrix/client/v3/rooms/{roomId}/initialSync
     */
    InitialSyncResponse initialSync();

    /**
     * Sends a state event to this room.
     * <p>
     * A {@code JoinRules} content with the {@code knock}, {@code restricted} or {@code knock_restricted} rule is first
     * checked against the room version, read from {@code m.room.create} (GET
     * {@code /rooms/{roomId}/state/m.room.create}) and cached. An unknown or unreadable version does not prevent
     * sending. Contents of other classes are not checked.
     *
     * @param stateKey state key for the event; the empty string denotes the room's default state event
     * @param content  state-event content to send
     * @return the event identifier assigned by the homeserver
     * @throws RoomUpgradeRequiredMatrixException if the room version is known not to support the join rule
     * @throws MatrixException                    if the homeserver rejects the request or the response cannot be
     *                                                decoded
     * @throws NullPointerException               if {@code stateKey} or {@code content} is {@code null}
     * @spec https://spec.matrix.org/v1.19/client-server-api/#put_matrixclientv3roomsroomidstateeventtypestatekey PUT
     *       /_matrix/client/v3/rooms/{roomId}/state/{eventType}/{stateKey}
     * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv3roomsroomidstateeventtypestatekey GET
     *       /_matrix/client/v3/rooms/{roomId}/state/{eventType}/{stateKey}
     */
    EventId sendState(String stateKey, StateEventContent content);

    /**
     * Same as {@link #sendState(String, StateEventContent)}, with the time of the event set by an application service
     * (timestamp massaging).
     *
     * @param stateKey  state key for the event
     * @param content   state-event content to send
     * @param timestamp time to give to the event, sent with a millisecond precision, or {@code null} to let the
     *                      homeserver set it
     * @return the event identifier assigned by the homeserver
     * @throws IllegalStateException if {@code timestamp} is not {@code null} and the client does not belong to an
     *                                   application service; no request is sent
     * @throws MatrixException       if the homeserver rejects the request or the response cannot be decoded
     * @spec https://spec.matrix.org/v1.19/client-server-api/#put_matrixclientv3roomsroomidstateeventtypestatekey PUT
     *       /_matrix/client/v3/rooms/{roomId}/state/{eventType}/{stateKey}
     * @spec https://spec.matrix.org/v1.19/application-service-api/#timestamp-massaging Timestamp massaging
     */
    EventId sendState(String stateKey, StateEventContent content, Instant timestamp);

    /**
     * Sends a room message event.
     *
     * @param transactionId transaction identifier used to make retries idempotent
     * @param content       message content to send
     * @return the event identifier assigned by the homeserver
     * @throws MatrixException      if the homeserver rejects the request or the response cannot be decoded
     * @throws NullPointerException if {@code transactionId} or {@code content} is {@code null}
     * @spec https://spec.matrix.org/v1.19/client-server-api/#put_matrixclientv3roomsroomidsendeventtypetxnid PUT
     *       /_matrix/client/v3/rooms/{roomId}/send/{eventType}/{txnId}
     */
    EventId sendMessage(String transactionId, RoomMessage content);

    /**
     * Same as {@link #sendMessage(String, RoomMessage)}, with the time of the event set by an application service
     * (timestamp massaging).
     *
     * @param transactionId transaction identifier used to make retries idempotent
     * @param content       event content to send
     * @param timestamp     time to give to the event, sent with a millisecond precision, or {@code null} to let the
     *                          homeserver set it
     * @return the event identifier assigned by the homeserver
     * @throws IllegalStateException if {@code timestamp} is not {@code null} and the client does not belong to an
     *                                   application service; no request is sent
     * @throws MatrixException       if the homeserver rejects the request or the response cannot be decoded
     * @spec https://spec.matrix.org/v1.19/client-server-api/#put_matrixclientv3roomsroomidsendeventtypetxnid PUT
     *       /_matrix/client/v3/rooms/{roomId}/send/{eventType}/{txnId}
     * @spec https://spec.matrix.org/v1.19/application-service-api/#timestamp-massaging Timestamp massaging
     */
    EventId sendMessage(String transactionId, RoomMessage content, Instant timestamp);

    /**
     * Sends a timeline event of any type to this room, using the type returned by {@link EventContent#eventType()}. The
     * content is sent in canonical JSON, which refuses non-integer numbers. An {@link UnknownEventContent} sends its
     * raw content, so no type has to be registered.
     * <p>
     * State types belong to {@link #sendState(String, StateEventContent)}. A {@link StateEventContent} is refused, but
     * a content of a state type that does not implement it, including an {@link UnknownEventContent}, is sent as a
     * timeline event that changes no state.
     *
     * @param transactionId transaction identifier used to make retries idempotent
     * @param content       event content to send
     * @return the event identifier assigned by the homeserver
     * @throws MatrixException          if the homeserver rejects the request, the content cannot be serialized or the
     *                                      response cannot be decoded
     * @throws NullPointerException     if {@code transactionId} or {@code content} is {@code null}
     * @throws IllegalArgumentException if {@code content} is a {@link StateEventContent}
     * @spec https://spec.matrix.org/v1.19/client-server-api/#put_matrixclientv3roomsroomidsendeventtypetxnid PUT
     *       /_matrix/client/v3/rooms/{roomId}/send/{eventType}/{txnId}
     */
    EventId sendEvent(String transactionId, EventContent content);

    /**
     * Same as {@link #sendEvent(String, EventContent)}, with the time of the event set by an application service
     * (timestamp massaging).
     *
     * @param transactionId transaction identifier used to make retries idempotent
     * @param content       event content to send
     * @param timestamp     time to give to the event, sent with a millisecond precision, or {@code null} to let the
     *                          homeserver set it
     * @return the event identifier assigned by the homeserver
     * @throws IllegalStateException if {@code timestamp} is not {@code null} and the client does not belong to an
     *                                   application service; no request is sent
     * @throws MatrixException       if the homeserver rejects the request or the response cannot be decoded
     * @spec https://spec.matrix.org/v1.19/client-server-api/#put_matrixclientv3roomsroomidsendeventtypetxnid PUT
     *       /_matrix/client/v3/rooms/{roomId}/send/{eventType}/{txnId}
     * @spec https://spec.matrix.org/v1.19/application-service-api/#timestamp-massaging Timestamp massaging
     */
    EventId sendEvent(String transactionId, EventContent content, Instant timestamp);

    /**
     * Sends a redaction event as a room event.
     *
     * @param transactionId transaction identifier used to make retries idempotent
     * @param content       redaction-event content
     * @return the event identifier assigned by the homeserver
     * @throws MatrixException      if the homeserver rejects the request or the response cannot be decoded
     * @throws NullPointerException if {@code transactionId} or {@code content} is {@code null}
     * @spec https://spec.matrix.org/v1.19/client-server-api/#put_matrixclientv3roomsroomidsendeventtypetxnid PUT
     *       /_matrix/client/v3/rooms/{roomId}/send/{eventType}/{txnId}
     */
    EventId sendRedaction(String transactionId, Redaction content);

    /**
     * Same as {@link #sendRedaction(String, Redaction)}, with the time of the event set by an application service
     * (timestamp massaging).
     *
     * @param transactionId transaction identifier used to make retries idempotent
     * @param content       event content to send
     * @param timestamp     time to give to the event, sent with a millisecond precision, or {@code null} to let the
     *                          homeserver set it
     * @return the event identifier assigned by the homeserver
     * @throws IllegalStateException if {@code timestamp} is not {@code null} and the client does not belong to an
     *                                   application service; no request is sent
     * @throws MatrixException       if the homeserver rejects the request or the response cannot be decoded
     * @spec https://spec.matrix.org/v1.19/client-server-api/#put_matrixclientv3roomsroomidsendeventtypetxnid PUT
     *       /_matrix/client/v3/rooms/{roomId}/send/{eventType}/{txnId}
     * @spec https://spec.matrix.org/v1.19/application-service-api/#timestamp-massaging Timestamp massaging
     */
    EventId sendRedaction(String transactionId, Redaction content, Instant timestamp);

    /**
     * Redacts an existing event in this room.
     *
     * @param eventId       identifier of the event to redact
     * @param transactionId transaction identifier used to make retries idempotent
     * @param reason        optional explanation for the redaction
     * @return the event identifier of the resulting redaction event
     * @throws MatrixException      if the homeserver rejects the request or the response cannot be decoded
     * @throws NullPointerException if {@code eventId} or {@code transactionId} is {@code null}
     * @spec https://spec.matrix.org/v1.19/client-server-api/#put_matrixclientv3roomsroomidredacteventidtxnid PUT
     *       /_matrix/client/v3/rooms/{roomId}/redact/{eventId}/{txnId}
     */
    EventId redactEvent(EventId eventId, String transactionId, String reason);

    /**
     * Retrieves events surrounding a given event in this room.
     *
     * @param eventId event around which to retrieve context
     * @param filter  optional JSON-encoded event filter
     * @param limit   maximum number of events, or {@code null} to leave it unspecified
     * @return the event context
     * @throws MatrixException if the request fails or its response cannot be decoded
     * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv3roomsroomidcontexteventid GET
     *       /_matrix/client/v3/rooms/{roomId}/context/{eventId}
     */
    EventContextResponse getEventContext(EventId eventId, String filter, Integer limit);

    /**
     * Reports an issue with this room without associating it with a specific event.
     *
     * @param reason explanation for the report
     * @throws MatrixException if the homeserver rejects the request
     * @spec https://spec.matrix.org/v1.19/client-server-api/#post_matrixclientv3roomsroomidreport POST
     *       /_matrix/client/v3/rooms/{roomId}/report
     * @matrix.added v1.13
     */
    void report(String reason);

    /**
     * Reports an issue with a specific event in this room.
     *
     * @param eventId event to report
     * @param reason  explanation for the report
     * @throws MatrixException      if the homeserver rejects the request
     * @throws NullPointerException if {@code eventId} is {@code null}
     * @spec https://spec.matrix.org/v1.19/client-server-api/#post_matrixclientv3roomsroomidreporteventid POST
     *       /_matrix/client/v3/rooms/{roomId}/report/{eventId}
     */
    void report(EventId eventId, String reason);
}
