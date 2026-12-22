package io.github.fherbreteau.matrix_client.model.events.message;

import static java.util.Objects.requireNonNull;

import java.net.URI;
import java.util.Map;

import io.github.fherbreteau.matrix_client.model.ModelValues;
import io.github.fherbreteau.matrix_client.model.events.EventRegistrar;
import io.github.fherbreteau.matrix_client.model.events.relation.Mentions;
import io.github.fherbreteau.matrix_client.model.events.relation.RelatesTo;

/**
 * Content of an {@code m.room.message} event with the {@code m.location} message type, a real-world location.
 *
 * @param body            a description of the location, for example {@code Big Ben, London, UK}, or a content
 *                            description for accessibility, for example {@code location attachment}; never {@code null}
 * @param geoUri          the location, as a {@code geo:} URI (RFC 5870); never {@code null}
 * @param info            a thumbnail image of the location; {@code null} if absent
 * @param mMentions       the users and room mentioned by the message ({@code m.mentions}); {@code null} if absent
 * @param mNewContent     for an edit, the raw content replacing the original message ({@code m.new_content});
 *                            {@code null} otherwise
 * @param mRelatesTo      the relationship of the message to another event ({@code m.relates_to}), for a reply, a thread
 *                            message or an edit; {@code null} if absent
 * @param msgtype         the message type, always {@value #MSGTYPE}
 * @param otherProperties the other keys of the content; never {@code null} once decoded, possibly empty
 * @spec https://spec.matrix.org/v1.19/client-server-api/#mlocation m.location
 */
public record LocationMessage(String body, URI geoUri, LocationInfo info, Mentions mMentions,
        Map<String, Object> mNewContent, RelatesTo mRelatesTo, String msgtype, Map<String, Object> otherProperties)
        implements RoomMessage {

    /** Message type of a location message. */
    public static final String MSGTYPE = "m.location";

    static {
        EventRegistrar.getInstance().registerMessage(TYPE, MSGTYPE, LocationMessage.class);
    }

    /**
     * Creates a location message.
     *
     * @param body            the description of the location
     * @param geoUri          the {@code geo:} URI of the location
     * @param info            a thumbnail image of the location, or {@code null}
     * @param mMentions       the mentions, or {@code null}
     * @param mNewContent     the replacement content of an edit, or {@code null}
     * @param mRelatesTo      the relationship to another event, or {@code null}
     * @param msgtype         the message type, which must be {@value #MSGTYPE}
     * @param otherProperties the other keys of the content
     * @throws NullPointerException     if {@code body} or {@code geoUri} is {@code null}
     * @throws IllegalArgumentException if {@code msgtype} is not {@value #MSGTYPE}
     */
    public LocationMessage {
        requireNonNull(body);
        requireNonNull(geoUri);
        if (!MSGTYPE.equals(msgtype)) {
            throw new IllegalArgumentException("msgtype must be " + MSGTYPE + ": " + msgtype);
        }
        mNewContent = mNewContent == null ? Map.of() : ModelValues.immutableValue(mNewContent);
        otherProperties = otherProperties == null ? Map.of() : ModelValues.immutableValue(otherProperties);
    }

    /**
     * Creates a location message with the {@value #MSGTYPE} message type.
     *
     * @param body            the description of the location
     * @param geoUri          the {@code geo:} URI of the location
     * @param info            a thumbnail image of the location, or {@code null}
     * @param mMentions       the mentions, or {@code null}
     * @param mNewContent     the replacement content of an edit, or {@code null}
     * @param mRelatesTo      the relationship to another event, or {@code null}
     * @param otherProperties the other keys of the content
     * @throws NullPointerException if {@code body} or {@code geoUri} is {@code null}
     */
    public LocationMessage(String body, URI geoUri, LocationInfo info, Mentions mMentions,
            Map<String, Object> mNewContent, RelatesTo mRelatesTo, Map<String, Object> otherProperties) {
        this(body, geoUri, info, mMentions, mNewContent, mRelatesTo, MSGTYPE, otherProperties);
    }
}
