package io.github.fherbreteau.matrix_client.model.events.account;

import io.github.fherbreteau.matrix_client.model.ModelValues;
import java.util.Map;

import io.github.fherbreteau.matrix_client.model.events.EventContent;
import io.github.fherbreteau.matrix_client.model.events.EventRegistrar;

/**
 * Content of an {@code m.tag} room account data event, which holds the tags the user set on a room. Tags are only
 * visible to the user who set them.
 * <p>
 * Tag names are namespaced strings of at most 255 bytes: {@code m.*} is reserved for the tags of the specification
 * (clients ignore the ones they do not understand), {@code u.*} for user-defined tags whose display name is the part
 * after {@code u.}, and {@code tld.name.*} for tags of a given client. Tags without a namespace are interpreted as
 * user-defined tags whose display name is the whole name.
 *
 * @param tags            the tags of the room, each mapped to the information about the tag; {@code null} if absent
 * @param otherProperties the other keys of the content; never {@code null} once decoded, possibly empty
 * @spec https://spec.matrix.org/v1.19/client-server-api/#mtag m.tag
 * @spec https://spec.matrix.org/v1.19/client-server-api/#room-tagging Room Tagging
 */
public record Tag(Map<String, TagInfo> tags, Map<String, Object> otherProperties) implements EventContent {
    /** Creates a Tag value. */
    public Tag {
        tags = ModelValues.immutableValue(tags);
        otherProperties = otherProperties == null ? Map.of() : ModelValues.immutableValue(otherProperties);
    }

    /** The event type of this content: {@value}. */
    public static final String TYPE = "m.tag";

    /** Tag of the favourite rooms of the user, shown with higher precedence than other rooms. */
    public static final String FAVOURITE = "m.favourite";

    /** Tag of the rooms shown with lower precedence than others. */
    public static final String LOW_PRIORITY = "m.lowpriority";

    /** Tag that identifies a server notice room. */
    public static final String SERVER_NOTICE = "m.server_notice";

    /** Prefix of the user-defined tags; the rest of the name is the display name of the tag. */
    public static final String USER_PREFIX = "u.";

    static {
        EventRegistrar.getInstance().registerEvent(TYPE, Tag.class);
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

    /**
     * Information about a tag set on a room, for example how to order the rooms that have this tag. The object may hold
     * other data than the order.
     *
     * @param order           the position of the room among the rooms that have this tag, as a number between 0 and 1
     *                            compared so that 0 is displayed first; {@code null} if absent, in which case the room
     *                            appears after the rooms of this tag that have an order. A floating-point number:
     *                            account data is not subject to the Canonical JSON value rules, which forbid floats
     *                            only in room events and signed objects
     * @param otherProperties the other keys of the object; never {@code null} once decoded, possibly empty
     * @spec https://spec.matrix.org/v1.19/client-server-api/#mtag m.tag
     */
    public record TagInfo(Double order, Map<String, Object> otherProperties) {
        /** Creates a TagInfo value. */
        public TagInfo {
            otherProperties = otherProperties == null ? Map.of() : ModelValues.immutableValue(otherProperties);
        }

    }
}
