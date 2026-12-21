package io.github.fherbreteau.matrix_client.model.events.e2ee;

import static java.util.Objects.requireNonNull;

import java.util.Map;

import io.github.fherbreteau.matrix_client.model.ModelValues;
import io.github.fherbreteau.matrix_client.model.RoomId;
import io.github.fherbreteau.matrix_client.model.events.EventContent;
import io.github.fherbreteau.matrix_client.model.events.EventRegistrar;

/**
 * Content of an {@code m.room_key} to-device event, which shares the key of a Megolm session with another device. It is
 * sent encrypted as an {@code m.room.encrypted} event using Olm.
 *
 * @param algorithm       the encryption algorithm the key is used with; never {@code null}
 * @param roomId          the room where the key is used; never {@code null}
 * @param sessionId       the ID of the session the key is for; never {@code null}
 * @param sessionKey      the key of the session; never {@code null}
 * @param sharedHistory   {@code true} if the creator of the session considers it shareable with users invited later,
 *                            because the history visibility of the room was {@code shared} or {@code world_readable};
 *                            {@code null} if absent. Absence, or any value other than {@code true}, means the session
 *                            is not shareable. Added in Matrix v1.19.
 * @param otherProperties the other keys of the content; never {@code null} once decoded, possibly empty
 * @matrix.changed v1.19 Adds the shared_history property for shareable encryption sessions.
 * @spec https://spec.matrix.org/v1.19/client-server-api/#mroom_key m.room_key
 * @spec https://spec.matrix.org/v1.19/client-server-api/#shareable-encryption-sessions Shareable encryption sessions
 */
public record RoomKey(RoomKeyAlgorithm algorithm, RoomId roomId, String sessionId, String sessionKey,
        Boolean sharedHistory, Map<String, Object> otherProperties) implements EventContent {

    /** The event type of this content: {@value}. */
    public static final String TYPE = "m.room_key";

    static {
        EventRegistrar.getInstance().registerEvent(TYPE, RoomKey.class);
    }

    /**
     * Creates a room key content.
     *
     * @param algorithm       the encryption algorithm the key is used with
     * @param roomId          the room where the key is used
     * @param sessionId       the ID of the session
     * @param sessionKey      the key of the session
     * @param sharedHistory   whether the session is shareable, or {@code null}
     * @param otherProperties the other keys of the content
     * @throws NullPointerException if {@code algorithm}, {@code roomId}, {@code sessionId} or {@code sessionKey} is
     *                                  {@code null}
     */
    public RoomKey {
        requireNonNull(algorithm);
        requireNonNull(roomId);
        requireNonNull(sessionId);
        requireNonNull(sessionKey);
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
