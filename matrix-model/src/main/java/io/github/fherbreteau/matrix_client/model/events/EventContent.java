package io.github.fherbreteau.matrix_client.model.events;

/**
 * Content of an event, the {@code content} object whose structure depends on the event type.
 * <p>
 * Each event type supported by the SDK has its own implementation, which declares its type in a {@code TYPE} constant.
 * Applications and add-on modules can add implementations for custom event types, registered in the type registry of
 * {@code matrix-core}. A content of an unknown type, or that does not fit its model class, is an
 * {@link UnknownEventContent}.
 *
 * @spec https://spec.matrix.org/v1.19/client-server-api/#types-of-room-events Types of room events
 */
public interface EventContent {

    /**
     * Returns the event type this content belongs to, sent as the {@code type} of the event.
     *
     * @return the event type, for example {@code m.room.member}
     */
    String eventType();
}
