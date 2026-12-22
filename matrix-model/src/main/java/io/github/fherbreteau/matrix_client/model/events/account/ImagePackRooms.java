package io.github.fherbreteau.matrix_client.model.events.account;

import io.github.fherbreteau.matrix_client.model.ModelValues;
import java.util.Map;

import io.github.fherbreteau.matrix_client.model.RoomId;
import io.github.fherbreteau.matrix_client.model.events.EventContent;
import io.github.fherbreteau.matrix_client.model.events.EventRegistrar;

/**
 * Content of an {@code m.image_pack.rooms} global account data event, which lists the room image packs the user enabled
 * globally, so that their images are available in every room. Each pack is referenced by the ID of its room and the
 * state key of its {@code m.room.image_pack} state event.
 * <p>
 * The user may not be a member of a referenced room, in which case the client cannot access the images of the pack.
 *
 * @param rooms           the enabled packs: room ID mapped to the state keys of the enabled {@code m.room.image_pack}
 *                            events of that room, each mapped to an object reserved for future use, which clients treat
 *                            as opaque and keep unchanged when they modify the event. A room ID mapped to no state key
 *                            has no defined meaning. Required by the specification, but not checked since the event was
 *                            added after v1.10, so {@code null} if absent. Added in Matrix v1.19.
 * @param otherProperties the other keys of the content; never {@code null} once decoded, possibly empty
 * @spec https://spec.matrix.org/v1.19/client-server-api/#mimage_packrooms m.image_pack.rooms
 * @spec https://spec.matrix.org/v1.19/client-server-api/#user-image-packs User image packs
 * @matrix.added v1.19
 */
public record ImagePackRooms(Map<RoomId, Map<String, Map<String, Object>>> rooms, Map<String, Object> otherProperties)
        implements EventContent {
    /** Creates a ImagePackRooms value. */
    public ImagePackRooms {
        rooms = ModelValues.immutableValue(rooms);
        otherProperties = otherProperties == null ? Map.of() : ModelValues.immutableValue(otherProperties);
    }

    /** The event type of this content: {@value}. */
    public static final String TYPE = "m.image_pack.rooms";

    static {
        EventRegistrar.getInstance().registerEvent(TYPE, ImagePackRooms.class);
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
