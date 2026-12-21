package io.github.fherbreteau.matrix_client.model.events.message;

import static java.util.Objects.requireNonNull;

import java.util.List;
import java.util.Map;

import io.github.fherbreteau.matrix_client.model.DeviceId;
import io.github.fherbreteau.matrix_client.model.ModelValues;
import io.github.fherbreteau.matrix_client.model.UserId;
import io.github.fherbreteau.matrix_client.model.events.EventRegistrar;
import io.github.fherbreteau.matrix_client.model.events.relation.Mentions;
import io.github.fherbreteau.matrix_client.model.events.relation.RelatesTo;

/**
 * Content of an {@code m.room.message} event with the {@code m.key.verification.request} message type, which requests a
 * key verification in a room. Verifying the keys of another user is done in a room, preferably a direct messaging room;
 * a verification between the devices of one user uses the {@code m.key.verification.request} to-device event instead.
 * <p>
 * The event ID of this message identifies the verification: the following verification events of the room refer to it
 * with an {@code m.reference} relationship. Clients that support key verification hide {@code body} and
 * {@code formattedBody} and offer to accept or reject the request instead.
 *
 * @param body            a fallback message telling the user that their client does not support key verification;
 *                            {@code null} if absent. The schema of this message type does not require it, while
 *                            {@code m.room.message} requires a {@code body} on every message type.
 * @param format          the format of {@code formattedBody}, for example {@link RoomMessage#HTML_FORMAT}; required
 *                            when {@code formattedBody} is set, {@code null} otherwise
 * @param formattedBody   the formatted version of {@code body}; required when {@code format} is set, {@code null}
 *                            otherwise
 * @param fromDevice      the ID of the device that initiates the request; never {@code null}
 * @param methods         the verification methods supported by the sender, for example {@code m.sas.v1}; never
 *                            {@code null}
 * @param mMentions       the users and room mentioned by the message ({@code m.mentions}); {@code null} if absent
 * @param mNewContent     for an edit, the raw content replacing the original message ({@code m.new_content});
 *                            {@code null} otherwise
 * @param mRelatesTo      the relationship of the message to another event ({@code m.relates_to}); {@code null} if
 *                            absent
 * @param msgtype         the message type, always {@value #MSGTYPE}
 * @param to              the user the request is intended for; other users ignore the events related to this request.
 *                            Never {@code null}.
 * @param otherProperties the other keys of the content; never {@code null} once decoded, possibly empty
 * @spec https://spec.matrix.org/v1.19/client-server-api/#mroommessagemkeyverificationrequest m.room.message
 *       m.key.verification.request
 * @spec https://spec.matrix.org/v1.19/client-server-api/#key-verification-framework Key verification framework
 */
public record KeyVerificationRequestMessage(String body, String format, String formattedBody, DeviceId fromDevice,
        List<String> methods, Mentions mMentions, Map<String, Object> mNewContent, RelatesTo mRelatesTo, String msgtype,
        UserId to, Map<String, Object> otherProperties) implements RoomMessage {

    /** Message type of a key verification request. */
    public static final String MSGTYPE = "m.key.verification.request";

    static {
        EventRegistrar.getInstance().registerMessage(TYPE, MSGTYPE, KeyVerificationRequestMessage.class);
    }

    /**
     * Creates a key verification request.
     *
     * @param body            the fallback message, or {@code null}
     * @param format          the format of {@code formattedBody}, or {@code null}
     * @param formattedBody   the formatted fallback message, or {@code null}
     * @param fromDevice      the ID of the device that initiates the request
     * @param methods         the verification methods supported by the sender
     * @param mMentions       the mentions, or {@code null}
     * @param mNewContent     the replacement content of an edit, or {@code null}
     * @param mRelatesTo      the relationship to another event, or {@code null}
     * @param msgtype         the message type, which must be {@value #MSGTYPE}
     * @param to              the user the request is intended for
     * @param otherProperties the other keys of the content
     * @throws NullPointerException     if {@code fromDevice}, {@code methods} or {@code to} is {@code null}
     * @throws IllegalArgumentException if {@code msgtype} is not {@value #MSGTYPE}
     */
    public KeyVerificationRequestMessage {
        requireNonNull(fromDevice);
        methods = ModelValues.immutableValue(requireNonNull(methods));
        requireNonNull(to);
        if (!MSGTYPE.equals(msgtype)) {
            throw new IllegalArgumentException("msgtype must be " + MSGTYPE + ": " + msgtype);
        }
        mNewContent = mNewContent == null ? Map.of() : ModelValues.immutableValue(mNewContent);
        otherProperties = otherProperties == null ? Map.of() : ModelValues.immutableValue(otherProperties);
    }

    /**
     * Creates a key verification request with the {@value #MSGTYPE} message type.
     *
     * @param body            the fallback message, or {@code null}
     * @param format          the format of {@code formattedBody}, or {@code null}
     * @param formattedBody   the formatted fallback message, or {@code null}
     * @param fromDevice      the ID of the device that initiates the request
     * @param methods         the verification methods supported by the sender
     * @param mMentions       the mentions, or {@code null}
     * @param mNewContent     the replacement content of an edit, or {@code null}
     * @param mRelatesTo      the relationship to another event, or {@code null}
     * @param to              the user the request is intended for
     * @param otherProperties the other keys of the content
     * @throws NullPointerException if {@code fromDevice}, {@code methods} or {@code to} is {@code null}
     */
    public KeyVerificationRequestMessage(String body, String format, String formattedBody, DeviceId fromDevice,
            List<String> methods, Mentions mMentions, Map<String, Object> mNewContent, RelatesTo mRelatesTo, UserId to,
            Map<String, Object> otherProperties) {
        this(body, format, formattedBody, fromDevice, methods, mMentions, mNewContent, mRelatesTo, MSGTYPE, to,
                otherProperties);
    }
}
