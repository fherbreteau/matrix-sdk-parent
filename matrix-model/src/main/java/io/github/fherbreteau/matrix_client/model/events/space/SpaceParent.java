package io.github.fherbreteau.matrix_client.model.events.space;

import static java.util.Objects.requireNonNull;

import java.util.List;
import java.util.Map;

import io.github.fherbreteau.matrix_client.model.ModelValues;
import io.github.fherbreteau.matrix_client.model.events.EventRegistrar;
import io.github.fherbreteau.matrix_client.model.events.state.StateEventContent;

/**
 * Content of an {@code m.space.parent} state event, sent in a room to claim that it belongs to a space. The state key
 * is the room ID of the parent space.
 * <p>
 * Such a claim should be ignored unless the parent space holds a matching {@code m.space.child} event, or the sender
 * has a power level high enough to send {@code m.space.child} events in the parent space. A content without
 * {@code via}, which does not fit this record, means the room is not part of the parent space.
 *
 * @param canonical       whether this parent is the primary parent space of the room; {@code null} for the
 *                            specification default, {@code false}. When several parents are canonical, the one with the
 *                            lowest room ID, by Unicode code point, should be used.
 * @param via             the servers to try to join the parent space through; never {@code null}. When invalid, the
 *                            room is not part of the parent space.
 * @param otherProperties the keys of the content that match no other component; never {@code null} once decoded,
 *                            possibly empty
 * @spec https://spec.matrix.org/v1.19/client-server-api/#mspaceparent m.space.parent
 * @spec https://spec.matrix.org/v1.19/appendices/#routing Routing
 */
public record SpaceParent(Boolean canonical, List<String> via, Map<String, Object> otherProperties)
        implements StateEventContent {

    /** The event type of this content: {@value}. */
    public static final String TYPE = "m.space.parent";

    static {
        EventRegistrar.getInstance().registerEvent(TYPE, SpaceParent.class);
    }

    /**
     * Creates the content of a space parent event.
     *
     * @param canonical       whether this parent is the primary parent space of the room, or {@code null}
     * @param via             the servers to try to join the parent space through
     * @param otherProperties the keys of the content that match no other component
     * @throws NullPointerException if {@code via} is {@code null}
     */
    public SpaceParent {
        via = ModelValues.immutableValue(requireNonNull(via));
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
