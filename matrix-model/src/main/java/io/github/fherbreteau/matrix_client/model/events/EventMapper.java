package io.github.fherbreteau.matrix_client.model.events;

import java.util.Map;
import io.github.fherbreteau.matrix_client.model.events.state.room.Member;

/**
 * Converts the raw content of an event to the model class of its type, for example the content of an
 * {@code m.room.member} event to a {@link Member Member}.
 * <p>
 * The implementation is provided by the client and lives in {@code matrix-core}, which holds the registry of the event
 * types. It is immutable and thread-safe, and does not cache its results: each call converts the content again.
 * <p>
 * This is an SDK abstraction: it has no counterpart in the Matrix specification.
 */
public interface EventMapper {

    /**
     * Converts the raw content of an event.
     *
     * @param type    the event type, for example {@code m.room.member}
     * @param content the raw content of the event, as decoded from JSON
     * @return the content as the model class of {@code type}; an {@link UnknownEventContent} when the type is unknown,
     *         or when the content does not fit its model class (for example a content stripped by a redaction, or a
     *         value outside a closed set of the specification)
     * @throws NullPointerException if {@code type} or {@code content} is {@code null}
     */
    EventContent map(String type, Map<String, Object> content);
}
