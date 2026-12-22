package io.github.fherbreteau.matrix_client.model.events.space;

import java.util.List;
import java.util.Map;

import io.github.fherbreteau.matrix_client.model.ModelValues;
import io.github.fherbreteau.matrix_client.model.events.EventRegistrar;
import io.github.fherbreteau.matrix_client.model.events.state.StateEventContent;

/**
 * Content of an {@code m.space.child} state event, sent in a space to include a child room or space. The state key is
 * the room ID of the child. It has no effect in rooms that are not spaces.
 * <p>
 * A child is removed from the space by removing {@code via} from the content, for example by a redaction or by an empty
 * content; such a content does not fit this record.
 * <p>
 * The specification treats an {@code order} of the wrong type, or with invalid contents, as absent; the event mapper
 * converts such a value to an absent {@code order}.
 *
 * @param order           the key used to order the children of the space, compared lexicographically by Unicode code
 *                            point; at most 50 ASCII characters between {@code \x20} (space) and {@code \x7E}
 *                            ({@code ~}), an invalid value being treated as absent. {@code null} when absent or
 *                            invalid: children without valid order come after the others, ordered by the timestamp of
 *                            their event.
 * @param suggested       whether the child is suggested to, or of interest to, the members of the space, a rendering
 *                            hint for clients; {@code null} for the specification default, {@code false}
 * @param via             the servers to try to join the child room through; never {@code null}. When invalid, the child
 *                            room is not part of the space.
 * @param otherProperties the keys of the content that match no other component; never {@code null} once decoded,
 *                            possibly empty
 * @spec https://spec.matrix.org/v1.19/client-server-api/#mspacechild m.space.child
 * @spec https://spec.matrix.org/v1.19/appendices/#routing Routing
 */
public record SpaceChild(String order, Boolean suggested, List<String> via, Map<String, Object> otherProperties)
        implements StateEventContent {

    /** The event type of this content: {@value}. */
    public static final String TYPE = "m.space.child";

    static {
        EventRegistrar.getInstance().registerEvent(TYPE, SpaceChild.class);
    }

    /**
     * Creates the content of a space child event.
     *
     * @param order           the key used to order the children of the space, or {@code null}
     * @param suggested       whether the child is suggested, or {@code null}
     * @param via             the servers to try to join the child room through
     * @param otherProperties the keys of the content that match no other component
     * @throws NullPointerException if {@code via} is {@code null}
     */
    public SpaceChild {
        via = via == null ? List.of() : ModelValues.immutableValue(via);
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
