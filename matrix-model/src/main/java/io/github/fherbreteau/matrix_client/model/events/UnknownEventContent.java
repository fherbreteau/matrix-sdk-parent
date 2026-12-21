package io.github.fherbreteau.matrix_client.model.events;

import io.github.fherbreteau.matrix_client.model.ModelValues;
import static java.util.Objects.requireNonNull;

import java.util.Map;

/**
 * Content that the {@link EventMapper} could not convert to a model class: an event type the SDK does not know, or a
 * content that does not fit the model class of its type (for example a content emptied by a redaction, or holding a
 * value that Canonical JSON cannot represent). The raw content is kept as decoded from JSON.
 * <p>
 * This is an SDK abstraction: it has no counterpart in the Matrix specification.
 *
 * @param type    the event type; never {@code null}
 * @param content the raw content of the event; never {@code null}
 */
public record UnknownEventContent(String type, Map<String, Object> content) implements EventContent {

    /**
     * Creates an unknown content.
     *
     * @param type    the event type
     * @param content the raw content
     * @throws NullPointerException if {@code type} or {@code content} is {@code null}
     */
    public UnknownEventContent {
        content = ModelValues.immutableValue(content);

        requireNonNull(type);
        requireNonNull(content);
        content = ModelValues.immutableValue(content);
    }

    /**
     * Returns the event type stored in this unknown content.
     *
     * @return the event type
     */
    @Override
    public String eventType() {
        return type;
    }
}
