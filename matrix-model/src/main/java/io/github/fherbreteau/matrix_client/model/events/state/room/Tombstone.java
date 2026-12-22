package io.github.fherbreteau.matrix_client.model.events.state.room;

import static java.util.Objects.requireNonNull;

import java.util.Map;

import io.github.fherbreteau.matrix_client.model.ModelValues;
import io.github.fherbreteau.matrix_client.model.RoomId;
import io.github.fherbreteau.matrix_client.model.events.EventRegistrar;
import io.github.fherbreteau.matrix_client.model.events.state.StateEventContent;

/**
 * Content of an {@code m.room.tombstone} state event, which tells that the room has been upgraded to a different room
 * version and that clients should go to the new room. The state key is empty.
 * <p>
 * When joining the new room, clients should use the server name of the {@code sender} of the event as a {@code via}
 * server.
 *
 * @param body            a message defined by the server; never {@code null}
 * @param replacementRoom the ID of the new room ({@code replacement_room}); never {@code null}
 * @param otherProperties the keys of the content that match no other component; never {@code null} once decoded,
 *                            possibly empty
 * @spec https://spec.matrix.org/v1.19/client-server-api/#mroomtombstone m.room.tombstone
 */
public record Tombstone(String body, RoomId replacementRoom, Map<String, Object> otherProperties)
        implements StateEventContent {

    /** The event type of this content: {@value}. */
    public static final String TYPE = "m.room.tombstone";

    static {
        EventRegistrar.getInstance().registerEvent(TYPE, Tombstone.class);
    }

    /**
     * Creates the content of a tombstone event.
     *
     * @param body            a message defined by the server
     * @param replacementRoom the ID of the new room
     * @param otherProperties the keys of the content that match no other component
     * @throws NullPointerException if {@code body} or {@code replacementRoom} is {@code null}
     */
    public Tombstone {
        requireNonNull(body);
        requireNonNull(replacementRoom);
        otherProperties = otherProperties == null ? Map.of() : ModelValues.immutableValue(otherProperties);
    }

    /**
     * Returns the event type of this content.
     *
     * @return {@value #TYPE}
     */
    @Override
    public String eventType() {
        return TYPE;
    }
}
