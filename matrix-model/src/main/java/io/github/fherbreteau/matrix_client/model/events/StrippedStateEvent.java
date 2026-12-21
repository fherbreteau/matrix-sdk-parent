package io.github.fherbreteau.matrix_client.model.events;

import io.github.fherbreteau.matrix_client.model.ModelValues;
import static java.util.Objects.requireNonNull;

import java.util.Map;

import io.github.fherbreteau.matrix_client.model.UserId;

/**
 * State event reduced to the fields needed to preview a room before joining it: invites, knocks and room previews.
 *
 * @param content  the raw content of the event, converted by {@link #content(EventMapper)}; never {@code null}
 * @param sender   the user who sent the event; never {@code null}
 * @param stateKey the state key of the event; never {@code null}, possibly empty
 * @param type     the event type, for example {@code m.room.name}; never {@code null}
 * @spec https://spec.matrix.org/v1.19/client-server-api/#stripped-state Stripped state
 */
public record StrippedStateEvent(Map<String, Object> content, UserId sender, String stateKey, String type)
        implements Event {

    /**
     * Creates an event.
     *
     * @param content  the raw content of the event, converted by {@link #content(EventMapper)}; never {@code null}
     * @param sender   the user who sent the event; never {@code null}
     * @param stateKey the state key of the event; never {@code null}, possibly empty
     * @param type     the event type, for example {@code m.room.name}; never {@code null}
     * @throws NullPointerException if {@code content}, {@code sender}, {@code stateKey} or {@code type} is {@code null}
     */
    public StrippedStateEvent {
        content = ModelValues.immutableValue(content);

        requireNonNull(content);
        requireNonNull(sender);
        requireNonNull(stateKey);
        requireNonNull(type);
        content = ModelValues.immutableValue(content);
    }
}
