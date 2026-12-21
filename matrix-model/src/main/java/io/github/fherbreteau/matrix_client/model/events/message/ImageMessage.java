package io.github.fherbreteau.matrix_client.model.events.message;

import static java.util.Objects.requireNonNull;

import java.net.URI;
import java.util.Map;

import io.github.fherbreteau.matrix_client.model.ModelValues;
import io.github.fherbreteau.matrix_client.model.events.EventRegistrar;
import io.github.fherbreteau.matrix_client.model.events.relation.Mentions;
import io.github.fherbreteau.matrix_client.model.events.relation.RelatesTo;

/**
 * Content of an {@code m.room.message} event with the {@code m.image} message type, a single image with an optional
 * thumbnail. The image is referenced by {@code url} when unencrypted, or described by {@code file} when encrypted.
 *
 * @param body            the name of the uploaded file when {@code filename} is absent or equal to it, otherwise a
 *                            caption for the image; never {@code null}
 * @param file            the encrypted image; required if the image is encrypted, {@code null} otherwise
 * @param filename        the original name of the uploaded file; {@code null} if absent, in which case {@code body} is
 *                            the file name
 * @param format          the format of {@code formattedBody}, for example {@link RoomMessage#HTML_FORMAT}; required
 *                            when {@code formattedBody} is set, {@code null} otherwise
 * @param formattedBody   the formatted version of {@code body}, when it is a caption; required when {@code format} is
 *                            set, {@code null} otherwise
 * @param info            metadata about the image; {@code null} if absent
 * @param mMentions       the users and room mentioned by the message ({@code m.mentions}); {@code null} if absent
 * @param mNewContent     for an edit, the raw content replacing the original message ({@code m.new_content});
 *                            {@code null} otherwise
 * @param mRelatesTo      the relationship of the message to another event ({@code m.relates_to}), for a reply, a thread
 *                            message or an edit; {@code null} if absent
 * @param msgtype         the message type, always {@value #MSGTYPE}
 * @param url             the {@code mxc://} URI of the image; required if the image is unencrypted, {@code null}
 *                            otherwise
 * @param otherProperties the other keys of the content; never {@code null} once decoded, possibly empty
 * @spec https://spec.matrix.org/v1.19/client-server-api/#mimage m.image
 * @spec https://spec.matrix.org/v1.19/client-server-api/#media-captions Media captions
 */
public record ImageMessage(String body, EncryptedFile file, String filename, String format, String formattedBody,
        ImageInfo info, Mentions mMentions, Map<String, Object> mNewContent, RelatesTo mRelatesTo, String msgtype,
        URI url, Map<String, Object> otherProperties) implements MediaMessage {

    /** Message type of an image message. */
    public static final String MSGTYPE = "m.image";

    static {
        EventRegistrar.getInstance().registerMessage(TYPE, MSGTYPE, ImageMessage.class);
    }

    /**
     * Creates an image message.
     *
     * @param body            the file name or the caption
     * @param file            the encrypted image, or {@code null}
     * @param filename        the original name of the uploaded file, or {@code null}
     * @param format          the format of {@code formattedBody}, or {@code null}
     * @param formattedBody   the formatted caption, or {@code null}
     * @param info            metadata about the image, or {@code null}
     * @param mMentions       the mentions, or {@code null}
     * @param mNewContent     the replacement content of an edit, or {@code null}
     * @param mRelatesTo      the relationship to another event, or {@code null}
     * @param msgtype         the message type, which must be {@value #MSGTYPE}
     * @param url             the URI of the unencrypted image, or {@code null}
     * @param otherProperties the other keys of the content
     * @throws NullPointerException     if {@code body} is {@code null}
     * @throws IllegalArgumentException if {@code msgtype} is not {@value #MSGTYPE}
     */
    public ImageMessage {
        requireNonNull(body);
        if (!MSGTYPE.equals(msgtype)) {
            throw new IllegalArgumentException("msgtype must be " + MSGTYPE + ": " + msgtype);
        }
        mNewContent = mNewContent == null ? Map.of() : ModelValues.immutableValue(mNewContent);
        otherProperties = otherProperties == null ? Map.of() : ModelValues.immutableValue(otherProperties);
    }

    /**
     * Creates an image message with the {@value #MSGTYPE} message type.
     *
     * @param body            the file name or the caption
     * @param file            the encrypted image, or {@code null}
     * @param filename        the original name of the uploaded file, or {@code null}
     * @param format          the format of {@code formattedBody}, or {@code null}
     * @param formattedBody   the formatted caption, or {@code null}
     * @param info            metadata about the image, or {@code null}
     * @param mMentions       the mentions, or {@code null}
     * @param mNewContent     the replacement content of an edit, or {@code null}
     * @param mRelatesTo      the relationship to another event, or {@code null}
     * @param url             the URI of the unencrypted image, or {@code null}
     * @param otherProperties the other keys of the content
     * @throws NullPointerException if {@code body} is {@code null}
     */
    public ImageMessage(String body, EncryptedFile file, String filename, String format, String formattedBody,
            ImageInfo info, Mentions mMentions, Map<String, Object> mNewContent, RelatesTo mRelatesTo, URI url,
            Map<String, Object> otherProperties) {
        this(body, file, filename, format, formattedBody, info, mMentions, mNewContent, mRelatesTo, MSGTYPE, url,
                otherProperties);
    }
}
