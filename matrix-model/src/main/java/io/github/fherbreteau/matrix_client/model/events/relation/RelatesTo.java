package io.github.fherbreteau.matrix_client.model.events.relation;

import java.util.Map;

import io.github.fherbreteau.matrix_client.model.EventId;
import io.github.fherbreteau.matrix_client.model.ModelValues;

/**
 * Relationship of an event to another event, the {@code m.relates_to} object of its content.
 * <p>
 * The fields to set depend on the relationship. A reply only has {@code mInReplyTo}, without {@code relType}; an
 * annotation has {@code relType} {@code m.annotation}, {@code eventId} and {@code key}; a thread message has
 * {@code relType} {@code m.thread}, {@code eventId}, and for clients without thread support {@code isFallingBack} and
 * {@code mInReplyTo}. No component is checked, since none is present in every relationship.
 *
 * @param eventId         the ID of the event this event relates to; {@code null} for a reply
 * @param isFallingBack   for a thread message only, whether {@code mInReplyTo} is only a fallback for clients without
 *                            thread support rather than a real reply; {@code null} for the specification default,
 *                            {@code false}
 * @param key             for an annotation only, the annotation itself, for example an emoji for a reaction;
 *                            {@code null} otherwise
 * @param mInReplyTo      the event this event replies to ({@code m.in_reply_to}); {@code null} if it is not a reply
 * @param relType         the namespaced relationship type, for example {@code m.annotation}, {@code m.reference},
 *                            {@code m.replace} or {@code m.thread}; other namespaced types are allowed. {@code null}
 *                            for a reply.
 * @param otherProperties the other keys of the object; never {@code null} once decoded, possibly empty
 * @spec https://spec.matrix.org/v1.19/client-server-api/#forming-relationships-between-events Forming relationships
 *       between events
 * @spec https://spec.matrix.org/v1.19/client-server-api/#rich-replies Rich replies
 * @spec https://spec.matrix.org/v1.19/client-server-api/#threading Threading
 * @spec https://spec.matrix.org/v1.19/client-server-api/#event-annotations-and-reactions Event annotations and
 *       reactions
 */
public record RelatesTo(EventId eventId, Boolean isFallingBack, String key, InReplyTo mInReplyTo, String relType,
        Map<String, Object> otherProperties) {
    /** Creates a RelatesTo value. */
    public RelatesTo {
        otherProperties = otherProperties == null ? Map.of() : ModelValues.immutableValue(otherProperties);
    }

    /** Relationship type of an annotation, such as a reaction. */
    public static final String ANNOTATION = "m.annotation";

    /** Relationship type of a reference to another event. */
    public static final String REFERENCE = "m.reference";

    /** Relationship type of an edit, which replaces the content of another event. */
    public static final String REPLACE = "m.replace";

    /** Relationship type of a message in a thread. */
    public static final String THREAD = "m.thread";
}
