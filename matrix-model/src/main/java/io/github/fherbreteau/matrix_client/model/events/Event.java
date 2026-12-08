package io.github.fherbreteau.matrix_client.model.events;

import java.util.Map;
import java.util.List;

/**
 * Event of any shape returned or accepted by the homeserver. Every shape keeps its {@code content} raw, as decoded from
 * JSON, and converts it on demand through an {@link EventMapper}.
 * <p>
 * The specification defines several shapes, which differ by the fields around {@code type} and {@code content}: room
 * events with or without their room ID, stripped state events, basic events (account data, ephemeral events), presence
 * events and to-device events.
 *
 * @spec https://spec.matrix.org/v1.19/client-server-api/#events Events
 */
public sealed interface Event permits BasicEvent, PresenceEvent, ToDeviceEvent, ClientEvent, ClientEventWithoutRoomId,
        StateEvent, StrippedStateEvent, StrippedChildStateEvent {

    /**
     * Returns the type of the event.
     *
     * @return the event type, for example {@code m.room.message}
     */
    String type();

    /**
     * Returns the content of the event, as decoded from JSON.
     *
     * @return the raw content: nested {@link Map}, {@link List}, {@link String}, {@link Number}, {@link Boolean} and
     *         {@code null} values, in the order of the JSON keys
     */
    Map<String, Object> content();

    /**
     * Converts the content of the event to the model class of its type.
     *
     * @param mapper the mapper of the client, which knows the content class of each event type
     * @return the content as its model class, or an {@link UnknownEventContent} when the type is unknown or the content
     *         does not fit its model class (for example a redacted content)
     * @throws NullPointerException if {@code mapper} is {@code null}
     */
    default EventContent content(EventMapper mapper) {
        return mapper.map(type(), content());
    }
}
