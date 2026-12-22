package io.github.fherbreteau.matrix_client.model.events.state.room;

import static java.util.Objects.requireNonNull;

import java.util.List;
import java.util.Map;

import io.github.fherbreteau.matrix_client.model.ModelValues;
import io.github.fherbreteau.matrix_client.model.ProtocolEnumValue;
import io.github.fherbreteau.matrix_client.model.RoomId;
import io.github.fherbreteau.matrix_client.model.events.EventRegistrar;
import io.github.fherbreteau.matrix_client.model.events.state.StateEventContent;

/**
 * Content of an {@code m.room.join_rules} state event, which tells who can join the room and how. The state key is
 * empty.
 * <p>
 * Redaction: a redaction keeps {@code join_rule} and, from room version 8, {@code allow}.
 *
 * @param allow           for the {@link JoinRule#RESTRICTED} and {@link JoinRule#KNOCK_RESTRICTED} rules, the
 *                            conditions of which the user needs to satisfy only one to join without an invite;
 *                            {@code null} when absent. Absent or improper conditions make a restricted room effectively
 *                            invite-only.
 * @param joinRule        the join rule of the room ({@code join_rule}); never {@code null}
 * @param otherProperties the keys of the content that match no other component; never {@code null} once decoded,
 *                            possibly empty
 * @spec https://spec.matrix.org/v1.19/client-server-api/#mroomjoin_rules m.room.join_rules
 */
public record JoinRules(List<AllowCondition> allow, JoinRule joinRule, Map<String, Object> otherProperties)
        implements StateEventContent {

    /** The event type of this content: {@value}. */
    public static final String TYPE = "m.room.join_rules";

    static {
        EventRegistrar.getInstance().registerEvent(TYPE, JoinRules.class);
    }

    /**
     * Creates the content of a join rules event.
     *
     * @param allow           the allow conditions of a restricted room, or {@code null}
     * @param joinRule        the join rule of the room
     * @param otherProperties the keys of the content that match no other component
     * @throws NullPointerException if {@code joinRule} is {@code null}
     */
    public JoinRules {
        allow = ModelValues.immutableValue(allow);
        requireNonNull(joinRule);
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
     * Condition that allows a user to join a restricted room without an invite.
     *
     * @param roomId the room whose joined members satisfy the condition ({@code room_id}); {@code null} when absent.
     *                   Required by the specification when {@code type} is
     *                   {@link AllowConditionType#M_ROOM_MEMBERSHIP}, but not checked: an improper condition only makes
     *                   the condition unsatisfiable.
     * @param type   the type of the condition; never {@code null}
     * @spec https://spec.matrix.org/v1.19/client-server-api/#mroomjoin_rules m.room.join_rules
     */
    public record AllowCondition(RoomId roomId, AllowConditionType type) {

        /**
         * Creates an allow condition.
         *
         * @param roomId the room whose joined members satisfy the condition, or {@code null}
         * @param type   the type of the condition
         * @throws NullPointerException if {@code type} is {@code null}
         */
        public AllowCondition {
            requireNonNull(type);
        }
    }

    /**
     * Type of an allow condition of a restricted room. The specification defines a closed set of values.
     *
     * @spec https://spec.matrix.org/v1.19/client-server-api/#mroomjoin_rules m.room.join_rules
     */
    public enum AllowConditionType implements ProtocolEnumValue {
        /** The user satisfies the condition if they are joined to the referenced room ({@code m.room_membership}). */
        M_ROOM_MEMBERSHIP("m.room_membership");

        private final String wireValue;

        AllowConditionType(String wireValue) {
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

    /**
     * Rule that tells who can join a room. The specification defines a closed set of values.
     * <p>
     * {@link #KNOCK}, {@link #RESTRICTED} and {@link #KNOCK_RESTRICTED} are only available in the room versions that
     * support them (from room versions 7, 8 and 10 respectively).
     *
     * @spec https://spec.matrix.org/v1.19/client-server-api/#mroomjoin_rules m.room.join_rules
     */
    public enum JoinRule implements ProtocolEnumValue {
        /** Anyone can join the room without any prior action ({@code public}). */
        PUBLIC("public"),
        /**
         * Users can request an invite by knocking; they can be invited, or denied by a kick or a ban; otherwise they
         * need an invite to join ({@code knock}).
         */
        KNOCK("knock"),
        /** Users must receive an invite from someone already in the room to join ({@code invite}). */
        INVITE("invite"),
        /** Reserved by the specification, without implementation nor significant meaning ({@code private}). */
        PRIVATE("private"),
        /**
         * Users who satisfy at least one of the allow conditions can join without prior action; the others need an
         * invite ({@code restricted}).
         */
        RESTRICTED("restricted"),
        /** Combination of {@link #KNOCK} and {@link #RESTRICTED} ({@code knock_restricted}). */
        KNOCK_RESTRICTED("knock_restricted");

        private final String wireValue;

        JoinRule(String wireValue) {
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
