package io.github.fherbreteau.matrix_client.model.events.state.room;

import java.util.List;
import java.util.Map;

import io.github.fherbreteau.matrix_client.model.ModelValues;
import io.github.fherbreteau.matrix_client.model.RoomAlias;
import io.github.fherbreteau.matrix_client.model.events.EventRegistrar;
import io.github.fherbreteau.matrix_client.model.events.state.StateEventContent;

/**
 * Content of an {@code m.room.canonical_alias} state event, which tells which alias should be considered the canonical
 * one, and which other aliases point to the room, for example to display or share it. The state key is empty.
 * <p>
 * The specification allows an empty string as {@code alias}, meaning no canonical alias. It is not a valid
 * {@link RoomAlias}, so the event mapper converts it to an absent {@code alias}.
 *
 * @param alias           the canonical alias of the room; {@code null} when absent, {@code null} or an empty string, in
 *                            which case the room has no canonical alias
 * @param altAliases      the other aliases the room advertises ({@code alt_aliases}), possibly present when
 *                            {@code alias} is not; {@code null} when absent
 * @param otherProperties the keys of the content that match no other component; never {@code null} once decoded,
 *                            possibly empty
 * @spec https://spec.matrix.org/v1.19/client-server-api/#mroomcanonical_alias m.room.canonical_alias
 */
public record CanonicalAlias(RoomAlias alias, List<RoomAlias> altAliases, Map<String, Object> otherProperties)
        implements StateEventContent {
    /** Creates a CanonicalAlias value. */
    public CanonicalAlias {
        altAliases = ModelValues.immutableValue(altAliases);
        otherProperties = otherProperties == null ? Map.of() : ModelValues.immutableValue(otherProperties);
    }

    /** The event type of this content: {@value}. */
    public static final String TYPE = "m.room.canonical_alias";

    static {
        EventRegistrar.getInstance().registerEvent(TYPE, CanonicalAlias.class);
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
