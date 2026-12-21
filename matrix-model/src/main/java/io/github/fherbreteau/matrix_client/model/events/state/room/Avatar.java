package io.github.fherbreteau.matrix_client.model.events.state.room;

import java.net.URI;
import java.util.Map;

import io.github.fherbreteau.matrix_client.model.ModelValues;
import io.github.fherbreteau.matrix_client.model.events.EventRegistrar;
import io.github.fherbreteau.matrix_client.model.events.message.AvatarInfo;
import io.github.fherbreteau.matrix_client.model.events.state.StateEventContent;

/**
 * Content of an {@code m.room.avatar} state event, the picture associated with a room, displayed alongside the room
 * information. Its state key is always empty. Room avatars cannot be encrypted.
 * <p>
 * A content without {@code url} means the room has no avatar, which removes a previous avatar. A redacted
 * {@code m.room.avatar} event has an empty content and therefore decodes as a room without avatar.
 *
 * @param info            metadata about the image; {@code null} if absent
 * @param url             the {@code mxc://} URI of the image; {@code null} if the room has no avatar
 * @param otherProperties the other keys of the content; never {@code null} once decoded, possibly empty
 * @spec https://spec.matrix.org/v1.19/client-server-api/#mroomavatar m.room.avatar
 */
public record Avatar(AvatarInfo info, URI url, Map<String, Object> otherProperties) implements StateEventContent {
    /** Creates a Avatar value. */
    public Avatar {
        otherProperties = otherProperties == null ? Map.of() : ModelValues.immutableValue(otherProperties);
    }

    /** Event type of a room avatar. */
    public static final String TYPE = "m.room.avatar";

    static {
        EventRegistrar.getInstance().registerEvent(TYPE, Avatar.class);
    }

    /**
     * Returns the event type of a room avatar.
     *
     * @return {@value #TYPE}
     */
    @Override
    public String eventType() {
        return TYPE;
    }
}
