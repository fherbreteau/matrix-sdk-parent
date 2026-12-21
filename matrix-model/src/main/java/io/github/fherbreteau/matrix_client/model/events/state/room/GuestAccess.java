package io.github.fherbreteau.matrix_client.model.events.state.room;

import static java.util.Objects.requireNonNull;

import java.util.Map;

import io.github.fherbreteau.matrix_client.model.ModelValues;
import io.github.fherbreteau.matrix_client.model.ProtocolEnumValue;
import io.github.fherbreteau.matrix_client.model.events.EventRegistrar;
import io.github.fherbreteau.matrix_client.model.events.state.StateEventContent;

/**
 * Content of an {@code m.room.guest_access} state event, which tells whether guest users can join the room. The state
 * key is empty. When the room has no such event, servers act as if its value were {@link Access#FORBIDDEN}.
 *
 * @param guestAccess     whether guests can join the room ({@code guest_access}); never {@code null}
 * @param otherProperties the keys of the content that match no other component; never {@code null} once decoded,
 *                            possibly empty
 * @spec https://spec.matrix.org/v1.19/client-server-api/#mroomguest_access m.room.guest_access
 */
public record GuestAccess(Access guestAccess, Map<String, Object> otherProperties) implements StateEventContent {

    /** The event type of this content: {@value}. */
    public static final String TYPE = "m.room.guest_access";

    static {
        EventRegistrar.getInstance().registerEvent(TYPE, GuestAccess.class);
    }

    /**
     * Creates the content of a guest access event.
     *
     * @param guestAccess     whether guests can join the room
     * @param otherProperties the keys of the content that match no other component
     * @throws NullPointerException if {@code guestAccess} is {@code null}
     */
    public GuestAccess {
        requireNonNull(guestAccess);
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
     * Whether guests can join a room. The specification defines a closed set of values.
     *
     * @spec https://spec.matrix.org/v1.19/client-server-api/#mroomguest_access m.room.guest_access
     */
    public enum Access implements ProtocolEnumValue {
        /** Guests can join the room ({@code can_join}). */
        CAN_JOIN("can_join"),
        /** Guests cannot join the room ({@code forbidden}). */
        FORBIDDEN("forbidden");

        private final String wireValue;

        Access(String wireValue) {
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
