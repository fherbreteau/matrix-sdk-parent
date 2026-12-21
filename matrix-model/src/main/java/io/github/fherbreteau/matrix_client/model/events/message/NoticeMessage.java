package io.github.fherbreteau.matrix_client.model.events.message;

import static java.util.Objects.requireNonNull;

import java.util.Map;

import io.github.fherbreteau.matrix_client.model.ModelValues;
import io.github.fherbreteau.matrix_client.model.events.EventRegistrar;
import io.github.fherbreteau.matrix_client.model.events.relation.Mentions;
import io.github.fherbreteau.matrix_client.model.events.relation.RelatesTo;

/**
 * Content of an {@code m.room.message} event with the {@code m.notice} message type, a message intended mainly for
 * responses from automated clients such as bots. It is treated like a {@link TextMessage}, except that clients display
 * it distinctly and must never respond to it automatically, which prevents loops between automated clients.
 *
 * @param body            the notice text, in plain text; never {@code null}
 * @param format          the format of {@code formattedBody}, for example {@link RoomMessage#HTML_FORMAT}; required
 *                            when {@code formattedBody} is set, {@code null} otherwise
 * @param formattedBody   the formatted version of {@code body}; required when {@code format} is set, {@code null} for a
 *                            plain text message
 * @param mMentions       the users and room mentioned by the message ({@code m.mentions}); {@code null} if absent
 * @param mNewContent     for an edit, the raw content replacing the original message ({@code m.new_content});
 *                            {@code null} otherwise
 * @param mRelatesTo      the relationship of the message to another event ({@code m.relates_to}), for a reply, a thread
 *                            message or an edit; {@code null} if absent
 * @param msgtype         the message type, always {@value #MSGTYPE}
 * @param otherProperties the other keys of the content; never {@code null} once decoded, possibly empty
 * @spec https://spec.matrix.org/v1.19/client-server-api/#mnotice m.notice
 */
public record NoticeMessage(String body, String format, String formattedBody, Mentions mMentions,
        Map<String, Object> mNewContent, RelatesTo mRelatesTo, String msgtype, Map<String, Object> otherProperties)
        implements RoomMessage {

    /** Message type of a notice message. */
    public static final String MSGTYPE = "m.notice";

    static {
        EventRegistrar.getInstance().registerMessage(TYPE, MSGTYPE, NoticeMessage.class);
    }

    /**
     * Creates a notice message.
     *
     * @param body            the body of the message
     * @param format          the format of {@code formattedBody}, or {@code null}
     * @param formattedBody   the formatted body, or {@code null}
     * @param mMentions       the mentions, or {@code null}
     * @param mNewContent     the replacement content of an edit, or {@code null}
     * @param mRelatesTo      the relationship to another event, or {@code null}
     * @param msgtype         the message type, which must be {@value #MSGTYPE}
     * @param otherProperties the other keys of the content
     * @throws NullPointerException     if {@code body} is {@code null}
     * @throws IllegalArgumentException if {@code msgtype} is not {@value #MSGTYPE}
     */
    public NoticeMessage {
        requireNonNull(body);
        if (!MSGTYPE.equals(msgtype)) {
            throw new IllegalArgumentException("msgtype must be " + MSGTYPE + ": " + msgtype);
        }
        mNewContent = mNewContent == null ? Map.of() : ModelValues.immutableValue(mNewContent);
        otherProperties = otherProperties == null ? Map.of() : ModelValues.immutableValue(otherProperties);
    }

    /**
     * Creates a notice message with the {@value #MSGTYPE} message type.
     *
     * @param body            the body of the message
     * @param format          the format of {@code formattedBody}, or {@code null}
     * @param formattedBody   the formatted body, or {@code null}
     * @param mMentions       the mentions, or {@code null}
     * @param mNewContent     the replacement content of an edit, or {@code null}
     * @param mRelatesTo      the relationship to another event, or {@code null}
     * @param otherProperties the other keys of the content
     * @throws NullPointerException if {@code body} is {@code null}
     */
    public NoticeMessage(String body, String format, String formattedBody, Mentions mMentions,
            Map<String, Object> mNewContent, RelatesTo mRelatesTo, Map<String, Object> otherProperties) {
        this(body, format, formattedBody, mMentions, mNewContent, mRelatesTo, MSGTYPE, otherProperties);
    }
}
