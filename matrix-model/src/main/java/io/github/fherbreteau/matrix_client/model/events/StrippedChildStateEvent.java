package io.github.fherbreteau.matrix_client.model.events;

import io.github.fherbreteau.matrix_client.model.ModelValues;
import static java.util.Objects.requireNonNull;

import java.util.Map;
import java.time.Instant;

import io.github.fherbreteau.matrix_client.model.UserId;

/**
 * Stripped {@code m.space.child} state event of a space, as returned by the space hierarchy, with the time it was sent.
 *
 * @param content        the raw content of the event, converted by {@link #content(EventMapper)}; never {@code null}
 * @param originServerTs when the originating homeserver received the event; never {@code null}
 * @param sender         the user who sent the event; never {@code null}
 * @param stateKey       the state key of the event, the ID of the child room; never {@code null}
 * @param type           the event type, {@code m.space.child}; never {@code null}
 * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv1roomsroomidhierarchy_response-200_strippedchildstateevent
 *       StrippedChildStateEvent
 */
public record StrippedChildStateEvent(Map<String, Object> content, Instant originServerTs, UserId sender,
        String stateKey, String type) implements Event {

    /**
     * Creates an event.
     *
     * @param content        the raw content of the event, converted by {@link #content(EventMapper)}; never
     *                           {@code null}
     * @param originServerTs when the originating homeserver received the event; never {@code null}
     * @param sender         the user who sent the event; never {@code null}
     * @param stateKey       the state key of the event, the ID of the child room; never {@code null}
     * @param type           the event type, {@code m.space.child}; never {@code null}
     * @throws NullPointerException if {@code content}, {@code originServerTs}, {@code sender}, {@code stateKey} or
     *                                  {@code type} is {@code null}
     */
    public StrippedChildStateEvent {
        content = ModelValues.immutableValue(content);

        requireNonNull(content);
        requireNonNull(originServerTs);
        requireNonNull(sender);
        requireNonNull(stateKey);
        requireNonNull(type);
        content = ModelValues.immutableValue(content);
    }
}
