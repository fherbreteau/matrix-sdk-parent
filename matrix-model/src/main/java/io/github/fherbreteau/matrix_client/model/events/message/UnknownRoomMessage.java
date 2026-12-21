package io.github.fherbreteau.matrix_client.model.events.message;

import static java.util.Objects.requireNonNull;

import java.util.Map;

import io.github.fherbreteau.matrix_client.model.ModelValues;
import io.github.fherbreteau.matrix_client.model.events.EventRegistrar;
import io.github.fherbreteau.matrix_client.model.events.relation.Mentions;
import io.github.fherbreteau.matrix_client.model.events.relation.RelatesTo;

/**
 * Content of an {@code m.room.message} event whose message type has no dedicated record, for example a custom message
 * type of an application. Clients that cannot display a message type display its plain text {@code body} instead.
 * <p>
 * Only the fields that every message carries are components; the fields specific to the message type are kept in
 * {@code otherProperties}.
 *
 * @param body            the plain text representation of the message; never {@code null}
 * @param mMentions       the users and room mentioned by the message ({@code m.mentions}); {@code null} if absent
 * @param mNewContent     for an edit, the raw content replacing the original message ({@code m.new_content});
 *                            {@code null} otherwise
 * @param mRelatesTo      the relationship of the message to another event ({@code m.relates_to}), for a reply, a thread
 *                            message or an edit; {@code null} if absent
 * @param msgtype         the message type; never {@code null}
 * @param otherProperties the other keys of the content, including the fields specific to the message type; never
 *                            {@code null} once decoded, possibly empty
 * @spec https://spec.matrix.org/v1.19/client-server-api/#mroommessage m.room.message
 * @spec https://spec.matrix.org/v1.19/client-server-api/#mroommessage-msgtypes m.room.message msgtypes
 */
public record UnknownRoomMessage(String body, Mentions mMentions, Map<String, Object> mNewContent, RelatesTo mRelatesTo,
        String msgtype, Map<String, Object> otherProperties) implements RoomMessage {

    static {
        EventRegistrar.getInstance().registerMessage(TYPE, null, UnknownRoomMessage.class);
    }

    /**
     * Creates a message of a message type without dedicated record.
     *
     * @param body            the plain text representation of the message
     * @param mMentions       the mentions, or {@code null}
     * @param mNewContent     the replacement content of an edit, or {@code null}
     * @param mRelatesTo      the relationship to another event, or {@code null}
     * @param msgtype         the message type
     * @param otherProperties the other keys of the content
     * @throws NullPointerException if {@code body} or {@code msgtype} is {@code null}
     */
    public UnknownRoomMessage {
        requireNonNull(body);
        requireNonNull(msgtype);
        mNewContent = mNewContent == null ? Map.of() : ModelValues.immutableValue(mNewContent);
        otherProperties = otherProperties == null ? Map.of() : ModelValues.immutableValue(otherProperties);
    }
}
