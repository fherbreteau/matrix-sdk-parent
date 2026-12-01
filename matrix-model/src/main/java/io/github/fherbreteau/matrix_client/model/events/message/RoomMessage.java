package io.github.fherbreteau.matrix_client.model.events.message;

import java.util.Map;

import io.github.fherbreteau.matrix_client.model.events.EventContent;
import io.github.fherbreteau.matrix_client.model.events.EventMapper;
import io.github.fherbreteau.matrix_client.model.events.UnknownEventContent;
import io.github.fherbreteau.matrix_client.model.events.relation.Mentions;
import io.github.fherbreteau.matrix_client.model.events.relation.RelatesTo;

/**
 * Content of an {@code m.room.message} event, a message sent in a room. Messages are not limited to text: the
 * {@code msgtype} field of the content gives the kind of message, and each kind has its own fields.
 * <p>
 * The {@code msgtype} field discriminates the implementations: one record per message type defined by the
 * specification, and {@link UnknownRoomMessage} for any other message type, since the set of message types is open.
 * Every message carries a plain text {@code body}, which clients display when they cannot render the message type.
 * <p>
 * Every message may also carry the generic properties of room events: a relationship to another event
 * ({@code m.relates_to}, for replies, threads and edits), the users and room it mentions ({@code m.mentions}), and for
 * an edit the replacement content ({@code m.new_content}). In an encrypted room, {@code m.relates_to} is sent in the
 * cleartext part of the {@code m.room.encrypted} event; a copy found in the decrypted payload must be ignored.
 * <p>
 * A redacted message has an empty content: it does not fit any implementation and is returned by the mapper as an
 * {@link UnknownEventContent}.
 *
 * @spec https://spec.matrix.org/v1.19/client-server-api/#mroommessage m.room.message
 * @spec https://spec.matrix.org/v1.19/client-server-api/#mroommessage-msgtypes m.room.message msgtypes
 * @spec https://spec.matrix.org/v1.19/client-server-api/#forming-relationships-between-events Forming relationships
 *       between events
 * @spec https://spec.matrix.org/v1.19/client-server-api/#event-replacements Event replacements
 * @spec https://spec.matrix.org/v1.19/client-server-api/#user-and-room-mentions User and room mentions
 */
public sealed interface RoomMessage extends EventContent permits TextMessage, EmoteMessage, NoticeMessage, MediaMessage,
        LocationMessage, ServerNoticeMessage, KeyVerificationRequestMessage, UnknownRoomMessage {

    /** Event type of a message. */
    String TYPE = "m.room.message";

    /**
     * Format of a {@code formatted_body} written in HTML, the only format the specification defines. The set of formats
     * is open.
     *
     * @spec https://spec.matrix.org/v1.19/client-server-api/#mroommessage-msgtypes m.room.message msgtypes
     */
    String HTML_FORMAT = "org.matrix.custom.html";

    /**
     * Returns the event type of a message.
     *
     * @return {@value #TYPE}
     */
    @Override
    default String eventType() {
        return TYPE;
    }

    /**
     * Returns the kind of message, which selects the implementation.
     *
     * @return the message type, for example {@code m.text} or {@code m.image}; never {@code null}
     */
    String msgtype();

    /**
     * Returns the plain text representation of the message, displayed by clients that cannot render its message type.
     *
     * @return the plain text body; never {@code null}, except for a {@link KeyVerificationRequestMessage} whose schema
     *         does not require it
     */
    String body();

    /**
     * Returns the users and room mentioned by the message ({@code m.mentions}).
     *
     * @return the mentions; {@code null} if the message has no {@code m.mentions} property. The specification
     *         recommends sending it, empty if needed, on every message.
     */
    Mentions mMentions();

    /**
     * Returns the replacement content of an edit ({@code m.new_content}), present when {@link #mRelatesTo()} has the
     * relationship type {@link RelatesTo#REPLACE}. It is a full message content, which can be converted with the
     * {@link EventMapper} and the type {@link #TYPE}.
     *
     * @return the raw replacement content; {@code null} if the message is not an edit
     */
    Map<String, Object> mNewContent();

    /**
     * Returns the relationship of the message to another event ({@code m.relates_to}): reply, thread, edit or
     * reference.
     *
     * @return the relationship; {@code null} if the message relates to no event
     */
    RelatesTo mRelatesTo();

    /**
     * Returns the keys of the content that match no field of the message type.
     *
     * @return the other keys; never {@code null} once decoded, possibly empty
     */
    Map<String, Object> otherProperties();
}
