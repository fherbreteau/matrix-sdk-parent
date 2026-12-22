package io.github.fherbreteau.matrix_client.model.events.account;

import io.github.fherbreteau.matrix_client.model.ModelValues;
import java.util.List;
import java.util.Map;

import io.github.fherbreteau.matrix_client.model.RoomId;
import io.github.fherbreteau.matrix_client.model.UserId;
import io.github.fherbreteau.matrix_client.model.events.EventContent;
import io.github.fherbreteau.matrix_client.model.events.EventRegistrar;

/**
 * Content of an {@code m.direct} global account data event, which tells which rooms the user considers as direct chats
 * with other users.
 * <p>
 * The content has no fixed key: each key is the ID of a user, and its value lists the rooms considered as direct chats
 * with that user. Both the inviting client and the invitee's client should record a direct chat here.
 *
 * @param rooms           the entries of the content whose key is a user ID (a key starting with {@code @}): for each
 *                            user, the IDs of the rooms considered as direct chats with that user; never {@code null}
 *                            once decoded, possibly empty
 * @param otherProperties the keys of the content that are not user IDs; never {@code null} once decoded, possibly empty
 * @spec https://spec.matrix.org/v1.19/client-server-api/#mdirect m.direct
 * @spec https://spec.matrix.org/v1.19/client-server-api/#direct-messaging Direct Messaging
 */
public record Direct(Map<UserId, List<RoomId>> rooms, Map<String, Object> otherProperties) implements EventContent {
    /** Creates a Direct value. */
    public Direct {
        rooms = ModelValues.immutableValue(rooms);
        otherProperties = otherProperties == null ? Map.of() : ModelValues.immutableValue(otherProperties);
    }

    /** The event type of this content: {@value}. */
    public static final String TYPE = "m.direct";

    static {
        EventRegistrar.getInstance().registerEvent(TYPE, Direct.class);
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
