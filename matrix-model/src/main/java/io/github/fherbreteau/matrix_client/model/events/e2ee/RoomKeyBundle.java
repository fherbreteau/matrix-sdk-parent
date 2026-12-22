package io.github.fherbreteau.matrix_client.model.events.e2ee;

import io.github.fherbreteau.matrix_client.model.ModelValues;
import java.util.Map;

import io.github.fherbreteau.matrix_client.model.RoomId;
import io.github.fherbreteau.matrix_client.model.events.EventContent;
import io.github.fherbreteau.matrix_client.model.events.EventRegistrar;
import io.github.fherbreteau.matrix_client.model.events.message.EncryptedFile;

/**
 * Content of an {@code m.room_key_bundle} to-device event, which shares a bundle of room keys with a user invited to
 * the room, so that the user can read the history of the room. It is sent encrypted as an {@code m.room.encrypted}
 * event using Olm, whose payload must carry the {@code sender_device_keys}.
 * <p>
 * The bundle itself is a {@code RoomKeyBundle} structure, uploaded as an encrypted file. Both fields are required by
 * the specification, but are not checked, since the event was added after Matrix v1.10.
 *
 * @param file            the location of the encrypted {@code RoomKeyBundle} and the keys to decrypt it; {@code null}
 *                            if absent. Added in Matrix v1.19.
 * @param roomId          the room the keys of the bundle relate to; {@code null} if absent. Added in Matrix v1.19.
 * @param otherProperties the other keys of the content; never {@code null} once decoded, possibly empty
 * @matrix.added v1.19
 * @spec https://spec.matrix.org/v1.19/client-server-api/#mroom_key_bundle m.room_key_bundle
 * @spec https://spec.matrix.org/v1.19/client-server-api/#sharing-keys-between-users Sharing keys between users
 * @spec https://spec.matrix.org/v1.19/client-server-api/#definition-roomkeybundle RoomKeyBundle
 */
public record RoomKeyBundle(EncryptedFile file, RoomId roomId, Map<String, Object> otherProperties)
        implements EventContent {
    /** Creates a RoomKeyBundle value. */
    public RoomKeyBundle {
        otherProperties = otherProperties == null ? Map.of() : ModelValues.immutableValue(otherProperties);
    }

    /** The event type of this content: {@value}. */
    public static final String TYPE = "m.room_key_bundle";

    static {
        EventRegistrar.getInstance().registerEvent(TYPE, RoomKeyBundle.class);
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
