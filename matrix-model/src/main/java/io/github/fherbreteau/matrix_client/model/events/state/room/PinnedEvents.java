package io.github.fherbreteau.matrix_client.model.events.state.room;

import static java.util.Objects.requireNonNull;

import java.util.List;
import java.util.Map;

import io.github.fherbreteau.matrix_client.model.EventId;
import io.github.fherbreteau.matrix_client.model.ModelValues;
import io.github.fherbreteau.matrix_client.model.events.EventRegistrar;
import io.github.fherbreteau.matrix_client.model.events.state.StateEventContent;

/**
 * Content of an {@code m.room.pinned_events} state event, which pins events of the room for the participants to review
 * later. The state key is empty.
 * <p>
 * The current user may not be allowed to see some of the pinned events, because of the visibility settings of the room;
 * clients decide whether each pinned event can be displayed.
 *
 * @param pinned          the IDs of the pinned events, in the order given by the sender; never {@code null}
 * @param otherProperties the keys of the content that match no other component; never {@code null} once decoded,
 *                            possibly empty
 * @spec https://spec.matrix.org/v1.19/client-server-api/#mroompinned_events m.room.pinned_events
 */
public record PinnedEvents(List<EventId> pinned, Map<String, Object> otherProperties) implements StateEventContent {

    /** The event type of this content: {@value}. */
    public static final String TYPE = "m.room.pinned_events";

    static {
        EventRegistrar.getInstance().registerEvent(TYPE, PinnedEvents.class);
    }

    /**
     * Creates the content of a pinned events event.
     *
     * @param pinned          the IDs of the pinned events
     * @param otherProperties the keys of the content that match no other component
     * @throws NullPointerException if {@code pinned} is {@code null}
     */
    public PinnedEvents {
        pinned = ModelValues.immutableValue(requireNonNull(pinned));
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
