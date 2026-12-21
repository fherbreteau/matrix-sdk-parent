package io.github.fherbreteau.matrix_client.model.events;

import io.github.fherbreteau.matrix_client.model.ModelValues;
import static java.util.Objects.requireNonNull;

import java.util.Map;

import io.github.fherbreteau.matrix_client.model.UserId;

/**
 * Presence update of a user, as returned in the {@code presence} part of a {@code /sync} response.
 *
 * @param content the raw content of the event, converted by {@link #content(EventMapper)}; never {@code null}
 * @param sender  the user whose presence changed; never {@code null}
 * @param type    the event type, {@code m.presence}; never {@code null}
 * @spec https://spec.matrix.org/v1.19/client-server-api/#mpresence m.presence
 */
public record PresenceEvent(Map<String, Object> content, UserId sender, String type) implements Event {

    /**
     * Creates an event.
     *
     * @param content the raw content of the event, converted by {@link #content(EventMapper)}; never {@code null}
     * @param sender  the user whose presence changed; never {@code null}
     * @param type    the event type, {@code m.presence}; never {@code null}
     * @throws NullPointerException if {@code content}, {@code sender} or {@code type} is {@code null}
     */
    public PresenceEvent {
        content = ModelValues.immutableValue(content);

        requireNonNull(content);
        requireNonNull(sender);
        requireNonNull(type);
        content = ModelValues.immutableValue(content);
    }
}
