package io.github.fherbreteau.matrix_client.model.events.ephemeral;

import static java.util.Objects.requireNonNull;

import java.util.List;
import java.util.Map;

import io.github.fherbreteau.matrix_client.model.ModelValues;
import io.github.fherbreteau.matrix_client.model.UserId;
import io.github.fherbreteau.matrix_client.model.events.EventContent;
import io.github.fherbreteau.matrix_client.model.events.EventRegistrar;

/**
 * Content of an {@code m.typing} ephemeral event, which lists the users currently typing in a room. The list replaces
 * what the client knew: every user absent from it is no longer typing.
 *
 * @param userIds         the users typing in the room; never {@code null}, empty if nobody is typing
 * @param otherProperties the other keys of the content; never {@code null} once decoded, possibly empty
 * @spec https://spec.matrix.org/v1.19/client-server-api/#mtyping m.typing
 * @spec https://spec.matrix.org/v1.19/client-server-api/#typing-notifications Typing Notifications
 */
public record Typing(List<UserId> userIds, Map<String, Object> otherProperties) implements EventContent {

    /** The event type of this content: {@value}. */
    public static final String TYPE = "m.typing";

    static {
        EventRegistrar.getInstance().registerEvent(TYPE, Typing.class);
    }

    /**
     * Creates a typing content.
     *
     * @param userIds         the users typing in the room
     * @param otherProperties the other keys of the content
     * @throws NullPointerException if {@code userIds} is {@code null}
     */
    public Typing {
        userIds = ModelValues.immutableValue(requireNonNull(userIds));
        otherProperties = otherProperties == null ? Map.of() : ModelValues.immutableValue(otherProperties);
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
}
