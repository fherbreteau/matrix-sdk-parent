package io.github.fherbreteau.matrix_client.model.events.state.room;

import static java.util.Objects.requireNonNull;

import java.util.Map;

import io.github.fherbreteau.matrix_client.model.ModelValues;
import io.github.fherbreteau.matrix_client.model.ProtocolEnumValue;
import io.github.fherbreteau.matrix_client.model.events.EventRegistrar;
import io.github.fherbreteau.matrix_client.model.events.state.StateEventContent;

/**
 * Content of an {@code m.room.history_visibility} state event, which tells whether users can see the events sent in a
 * room before they joined it. The state key is empty.
 * <p>
 * Redaction: a redaction keeps {@code history_visibility}.
 *
 * @param historyVisibility who can see the room history ({@code history_visibility}); never {@code null}
 * @param otherProperties   the keys of the content that match no other component; never {@code null} once decoded,
 *                              possibly empty
 * @spec https://spec.matrix.org/v1.19/client-server-api/#mroomhistory_visibility m.room.history_visibility
 */
public record HistoryVisibility(Visibility historyVisibility, Map<String, Object> otherProperties)
        implements StateEventContent {

    /** The event type of this content: {@value}. */
    public static final String TYPE = "m.room.history_visibility";

    static {
        EventRegistrar.getInstance().registerEvent(TYPE, HistoryVisibility.class);
    }

    /**
     * Creates the content of a history visibility event.
     *
     * @param historyVisibility who can see the room history
     * @param otherProperties   the keys of the content that match no other component
     * @throws NullPointerException if {@code historyVisibility} is {@code null}
     */
    public HistoryVisibility {
        requireNonNull(historyVisibility);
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

    /**
     * Who can see the history of a room. The specification defines a closed set of values. Each value applies to the
     * events sent while it is the current value; it cannot be changed retrospectively.
     *
     * @spec https://spec.matrix.org/v1.19/client-server-api/#mroomhistory_visibility m.room.history_visibility
     */
    public enum Visibility implements ProtocolEnumValue {
        /**
         * Joined members see the events from the point they were invited onwards, until their membership becomes
         * something other than {@code invite} or {@code join} ({@code invited}).
         */
        INVITED("invited"),
        /**
         * Joined members see the events from the point they joined onwards, until their membership becomes something
         * other than {@code join} ({@code joined}).
         */
        JOINED("joined"),
        /** Joined members see every event, including those sent before they joined ({@code shared}). */
        SHARED("shared"),
        /**
         * Any authenticated user, including guests and users who never joined the room, can see the events
         * ({@code world_readable}).
         */
        WORLD_READABLE("world_readable");

        private final String wireValue;

        Visibility(String wireValue) {
            this.wireValue = wireValue;
        }

        /**
         * Returns the exact protocol token.
         *
         * @return the protocol token
         */
        @Override
        public String wireValue() {
            return wireValue;
        }

    }
}
