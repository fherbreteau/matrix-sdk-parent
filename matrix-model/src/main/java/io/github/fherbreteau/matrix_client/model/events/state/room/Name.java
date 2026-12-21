package io.github.fherbreteau.matrix_client.model.events.state.room;

import static java.util.Objects.requireNonNull;

import java.util.Map;

import io.github.fherbreteau.matrix_client.model.ModelValues;
import io.github.fherbreteau.matrix_client.model.events.EventRegistrar;
import io.github.fherbreteau.matrix_client.model.events.state.StateEventContent;

/**
 * Content of an {@code m.room.name} state event, which sets the human-friendly name of the room, displayed to users.
 * Room names are not unique. The state key is empty.
 * <p>
 * A room whose {@code m.room.name} event has an absent, {@code null} or empty {@code name} is treated as a room without
 * name. Absent and {@code null} names do not fit this record (the content is then an unknown content); an empty name
 * does.
 *
 * @param name            the name of the room; never {@code null}, possibly empty
 * @param otherProperties the keys of the content that match no other component; never {@code null} once decoded,
 *                            possibly empty
 * @spec https://spec.matrix.org/v1.19/client-server-api/#mroomname m.room.name
 */
public record Name(String name, Map<String, Object> otherProperties) implements StateEventContent {

    /** The event type of this content: {@value}. */
    public static final String TYPE = "m.room.name";

    static {
        EventRegistrar.getInstance().registerEvent(TYPE, Name.class);
    }

    /**
     * Creates the content of a room name event.
     *
     * @param name            the name of the room
     * @param otherProperties the keys of the content that match no other component
     * @throws NullPointerException if {@code name} is {@code null}
     */
    public Name {
        requireNonNull(name);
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
