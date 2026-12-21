package io.github.fherbreteau.matrix_client.model.events;

import io.github.fherbreteau.matrix_client.model.ModelValues;
import static java.util.Objects.requireNonNull;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;

import io.github.fherbreteau.matrix_client.model.EventId;
import io.github.fherbreteau.matrix_client.model.Membership;
import io.github.fherbreteau.matrix_client.model.RoomId;
import io.github.fherbreteau.matrix_client.model.UserId;

/**
 * Event of a room, in the format the homeserver returns to clients.
 *
 * @param content        the raw content of the event, converted by {@link #content(EventMapper)}; never {@code null}
 * @param eventId        the ID of the event; never {@code null}
 * @param originServerTs when the originating homeserver received the event; never {@code null}
 * @param redacts        for an {@code m.room.redaction} event in a room of version 1 to 10 only, the ID of the redacted
 *                           event; {@code null} otherwise. From room version 11, the ID is in the {@code redacts} field
 *                           of the content.
 * @param roomId         the room the event belongs to; never {@code null}
 * @param sender         the user who sent the event; never {@code null}
 * @param stateKey       the state key, for state events only; {@code null} for other events. An empty string is a valid
 *                           state key.
 * @param type           the event type, for example {@code m.room.message}; never {@code null}
 * @param unsigned       the information added by the homeserver, which is not covered by the event signature;
 *                           {@code null} if none
 * @spec https://spec.matrix.org/v1.19/client-server-api/#room-event-format Room event format
 * @spec https://spec.matrix.org/v1.19/client-server-api/#mroomredaction m.room.redaction
 */
public record ClientEvent(Map<String, Object> content, EventId eventId, Instant originServerTs, EventId redacts,
        RoomId roomId, UserId sender, String stateKey, String type, UnsignedData unsigned) implements Event {

    /**
     * Creates an event.
     *
     * @param content        the raw content of the event
     * @param eventId        the ID of the event
     * @param originServerTs when the originating homeserver received the event
     * @param redacts        the ID of the redacted event, or {@code null}
     * @param roomId         the room the event belongs to
     * @param sender         the user who sent the event
     * @param stateKey       the state key, or {@code null}
     * @param type           the event type
     * @param unsigned       the information added by the homeserver, or {@code null}
     * @throws NullPointerException if {@code content}, {@code eventId}, {@code originServerTs}, {@code roomId},
     *                                  {@code sender} or {@code type} is {@code null}
     */
    public ClientEvent {
        content = ModelValues.immutableValue(content);

        requireNonNull(content);
        requireNonNull(eventId);
        requireNonNull(originServerTs);
        requireNonNull(roomId);
        requireNonNull(sender);
        requireNonNull(type);
        content = ModelValues.immutableValue(content);
    }

    /**
     * Tells whether this event is a state event, which updates the state of the room.
     *
     * @return {@code true} if the event has a state key, even an empty one
     */
    public boolean isState() {
        return stateKey != null;
    }

    /**
     * Tells whether the homeserver says that this event was redacted, from {@code unsigned.redacted_because}.
     * <p>
     * Servers should, but are not required to, include {@code redacted_because}: {@code false} does not prove that the
     * content is intact. A redacted content that no longer fits its model class is converted to an
     * {@link UnknownEventContent}.
     *
     * @return {@code true} if {@code unsigned.redacted_because} is present
     * @spec https://spec.matrix.org/v1.19/client-server-api/#redactions Redactions
     */
    public boolean isRedacted() {
        return unsigned != null && unsigned.redactedBecause() != null;
    }

    /**
     * Information added to an event by the homeserver, which is not covered by the event signature.
     *
     * @param age             the time elapsed between the event being sent and the response being generated, sent in
     *                            milliseconds; {@code null} if not given
     * @param membership      the membership of the requesting user at the time of the event; {@code null} if the server
     *                            omits it. Added in Matrix v1.11.
     * @param prevContent     for state events only, the raw content of the previous state event replaced by this one,
     *                            converted like {@code content}; {@code null} if none. It may itself be a redacted
     *                            content.
     * @param redactedBecause the redaction event, if this event was redacted; {@code null} otherwise
     * @param replacesState   for state events only, the ID of the state event replaced by this one; {@code null} if
     *                            none. Added in Matrix v1.19.
     * @param transactionId   the transaction ID given by the client when sending this event, only returned to that
     *                            client; {@code null} otherwise
     * @param otherProperties the other fields, for example the bundled aggregations of {@code m.relations}; never
     *                            {@code null} once decoded, possibly empty
     * @spec https://spec.matrix.org/v1.19/client-server-api/#definition-clientevent_unsigneddata ClientEvent
     *       UnsignedData
     * @spec https://spec.matrix.org/v1.19/client-server-api/#aggregations-of-child-events Aggregations of child events
     * @matrix.changed v1.11 Added {@code membership}.
     * @matrix.changed v1.19 Added {@code replaces_state}.
     */
    public record UnsignedData(Duration age, Membership membership, Map<String, Object> prevContent,
            ClientEvent redactedBecause, EventId replacesState, String transactionId,
            Map<String, Object> otherProperties) {
        /** Creates a UnsignedData value. */
        public UnsignedData {
            prevContent = ModelValues.immutableValue(prevContent);
            otherProperties = ModelValues.immutableValue(otherProperties);
        }

    }
}
