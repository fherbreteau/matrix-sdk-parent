package io.github.fherbreteau.matrix_client.model.events;

import io.github.fherbreteau.matrix_client.model.ModelValues;
import static java.util.Objects.requireNonNull;

import java.util.Map;

/**
 * Event made of a type and a content only: account data and ephemeral events (typing notifications, receipts).
 *
 * @param content the raw content of the event, converted by {@link #content(EventMapper)}; never {@code null}
 * @param type    the event type, for example {@code m.typing}; never {@code null}
 * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv3sync_response-200_event /sync Event
 */
public record BasicEvent(Map<String, Object> content, String type) implements Event {

    /**
     * Creates an event.
     *
     * @param content the raw content of the event, converted by {@link #content(EventMapper)}; never {@code null}
     * @param type    the event type, for example {@code m.typing}; never {@code null}
     * @throws NullPointerException if {@code content} or {@code type} is {@code null}
     */
    public BasicEvent {
        content = ModelValues.immutableValue(content);

        requireNonNull(content);
        requireNonNull(type);
        content = ModelValues.immutableValue(content);
    }
}
