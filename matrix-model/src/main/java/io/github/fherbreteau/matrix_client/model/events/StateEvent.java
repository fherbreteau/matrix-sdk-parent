package io.github.fherbreteau.matrix_client.model.events;

import io.github.fherbreteau.matrix_client.model.ModelValues;
import static java.util.Objects.requireNonNull;

import java.util.Map;

/**
 * State event to send when creating a room, as part of its initial state.
 *
 * @param content  the raw content of the event; never {@code null}
 * @param stateKey the state key; {@code null} for the specification default, the empty string
 * @param type     the event type, for example {@code m.room.join_rules}; never {@code null}
 * @spec https://spec.matrix.org/v1.19/client-server-api/#post_matrixclientv3createroom_request_stateevent StateEvent
 */
public record StateEvent(Map<String, Object> content, String stateKey, String type) implements Event {

    /**
     * Creates an event.
     *
     * @param content  the raw content of the event; never {@code null}
     * @param stateKey the state key; {@code null} for the specification default, the empty string
     * @param type     the event type, for example {@code m.room.join_rules}; never {@code null}
     * @throws NullPointerException if {@code content} or {@code type} is {@code null}
     */
    public StateEvent {
        content = ModelValues.immutableValue(content);

        requireNonNull(content);
        requireNonNull(type);
        content = ModelValues.immutableValue(content);
    }
}
