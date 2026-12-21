package io.github.fherbreteau.matrix_client.model.events.message;

import java.util.Map;

import io.github.fherbreteau.matrix_client.model.ModelValues;
import io.github.fherbreteau.matrix_client.model.events.EventContent;
import io.github.fherbreteau.matrix_client.model.events.EventRegistrar;
import io.github.fherbreteau.matrix_client.model.events.relation.RelatesTo;

/**
 * Content of an {@code m.reaction} event, a reaction to a previous event. The content has no property of its own: it
 * only holds an annotation relationship to the event reacted to.
 * <p>
 * Reactions are normally not encrypted, since they hold nothing but {@code m.relates_to}, which is always sent in
 * cleartext. A reaction cannot be edited: to change it, the client redacts it and sends a new one. A redacted reaction
 * has an empty content, which decodes as a reaction whose {@code mRelatesTo} is {@code null}.
 *
 * @param mRelatesTo      the event reacted to and the reaction ({@code m.relates_to}): {@code relType}
 *                            {@link RelatesTo#ANNOTATION}, the {@code eventId} of the event reacted to, and the
 *                            {@code key} of the reaction, usually an emoji including the Unicode emoji presentation
 *                            selector ({@code U+FE0F}) when the codepoint allows it; {@code null} if absent, for
 *                            example in a redacted reaction
 * @param otherProperties the other keys of the content; never {@code null} once decoded, possibly empty
 * @spec https://spec.matrix.org/v1.19/client-server-api/#mreaction m.reaction
 * @spec https://spec.matrix.org/v1.19/client-server-api/#event-annotations-and-reactions Event annotations and
 *       reactions
 */
public record Reaction(RelatesTo mRelatesTo, Map<String, Object> otherProperties) implements EventContent {
    /** Creates a Reaction value. */
    public Reaction {
        otherProperties = otherProperties == null ? Map.of() : ModelValues.immutableValue(otherProperties);
    }

    /** Event type of a reaction. */
    public static final String TYPE = "m.reaction";

    static {
        EventRegistrar.getInstance().registerEvent(TYPE, Reaction.class);
    }

    /**
     * Returns the event type of a reaction.
     *
     * @return {@value #TYPE}
     */
    @Override
    public String eventType() {
        return TYPE;
    }
}
