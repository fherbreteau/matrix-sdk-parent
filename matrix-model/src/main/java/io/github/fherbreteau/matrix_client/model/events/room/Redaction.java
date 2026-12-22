package io.github.fherbreteau.matrix_client.model.events.room;

import java.util.Map;

import io.github.fherbreteau.matrix_client.model.EventId;
import io.github.fherbreteau.matrix_client.model.ModelValues;
import io.github.fherbreteau.matrix_client.model.events.EventContent;
import io.github.fherbreteau.matrix_client.model.events.EventRegistrar;

/**
 * Content of an {@code m.room.redaction} room event (not a state event), created to redact another event: every key of
 * the redacted event not protected by the redaction algorithm of the room version is removed.
 * <p>
 * Room versions: in room versions 1 to 10, the ID of the redacted event is the top-level {@code redacts} property of
 * the event, outside of the content. From room version 11, it is the {@code redacts} property of the content. For
 * compatibility, servers should add the top-level property to events of room version 11 and later, and the content
 * property to events of older room versions, when serving them over the Client-Server API; neither is guaranteed.
 * <p>
 * Since Matrix v1.18, clients may send this event through {@code PUT /rooms/{roomId}/send/{eventType}/{txnId}} in every
 * room version, when the server advertises a version that supports it.
 * <p>
 * Redaction: a redaction of this event keeps {@code redacts} from room version 11, and removes the whole content in
 * older room versions.
 *
 * @param reason          the reason for the redaction; {@code null} if none
 * @param redacts         the ID of the redacted event; {@code null} when absent. Required in, and present from, room
 *                            version 11 (not checked, since the room version is not known here); in room versions 1 to
 *                            10, read the top-level {@code redacts} property of the event when this one is absent.
 * @param otherProperties the keys of the content that match no other component; never {@code null} once decoded,
 *                            possibly empty
 * @spec https://spec.matrix.org/v1.19/client-server-api/#mroomredaction m.room.redaction
 * @matrix.changed v1.18 Can be sent through {@code PUT /rooms/{roomId}/send/{eventType}/{txnId}}.
 */
public record Redaction(String reason, EventId redacts, Map<String, Object> otherProperties) implements EventContent {
    /** Creates a Redaction value. */
    public Redaction {
        otherProperties = otherProperties == null ? Map.of() : ModelValues.immutableValue(otherProperties);
    }

    /** The event type of this content: {@value}. */
    public static final String TYPE = "m.room.redaction";

    static {
        EventRegistrar.getInstance().registerEvent(TYPE, Redaction.class);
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
