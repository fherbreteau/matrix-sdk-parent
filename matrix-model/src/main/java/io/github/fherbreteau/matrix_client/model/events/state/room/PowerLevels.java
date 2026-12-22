package io.github.fherbreteau.matrix_client.model.events.state.room;

import java.util.Map;

import io.github.fherbreteau.matrix_client.model.ModelValues;
import io.github.fherbreteau.matrix_client.model.UserId;
import io.github.fherbreteau.matrix_client.model.events.EventRegistrar;
import io.github.fherbreteau.matrix_client.model.events.state.StateEventContent;

/**
 * Content of an {@code m.room.power_levels} state event, which sets the power level of each user and the level required
 * for each action in the room. The state key is empty.
 * <p>
 * Every level is optional and has a specification default, which this record never applies: an absent key is a
 * {@code null} component. Power levels are integers in the Canonical JSON range {@code [-(2**53)+1, (2**53)-1]}.
 * <p>
 * Room versions: in room versions 1 to 9, levels may be written as strings (for example {@code "50"}), and in room
 * versions 1 to 5 as floating-point numbers. The SDK does not support them: such contents do not fit this record and
 * are returned as unknown contents, so rooms older than version 10 whose power levels are not integers have no typed
 * power levels. From room version 12, room creators have an infinite power level and cannot be listed in {@code users}.
 * <p>
 * Redaction: a redaction keeps {@code ban}, {@code events}, {@code events_default}, {@code kick}, {@code redact},
 * {@code state_default}, {@code users} and {@code users_default}, plus {@code invite} from room version 11; it removes
 * {@code notifications}.
 *
 * @param ban             the level required to ban a user; {@code null} for the specification default, 50
 * @param events          the level required to send each event type, keyed by event type, overriding
 *                            {@code events_default} and {@code state_default}; {@code null} when absent. Changed in
 *                            Matrix v1.16: when creating a room of room version 12 or later, the server sets the level
 *                            of {@code m.room.tombstone} above {@code state_default}.
 * @param eventsDefault   the level required to send message events not listed in {@code events}
 *                            ({@code events_default}); {@code null} for the specification default, 0
 * @param invite          the level required to invite a user; {@code null} for the specification default, 0
 * @param kick            the level required to kick a user; {@code null} for the specification default, 50
 * @param notifications   the levels required to trigger notifications; {@code null} when absent
 * @param redact          the level required to redact an event sent by another user; {@code null} for the specification
 *                            default, 50. Redacting one's own events is governed by the level of the
 *                            {@code m.room.redaction} event type.
 * @param stateDefault    the level required to send state events not listed in {@code events} ({@code state_default});
 *                            {@code null} for the specification default, 50
 * @param users           the power level of specific users, keyed by user ID; {@code null} when absent. Changed in
 *                            Matrix v1.16: in room version 12 and later, room creators cannot be listed.
 * @param usersDefault    the power level of the users not listed in {@code users} ({@code users_default}); {@code null}
 *                            for the specification default, 0. Changed in Matrix v1.16: in room version 12 and later,
 *                            room creators have an infinite power level whatever this value.
 * @param otherProperties the keys of the content that match no other component; never {@code null} once decoded,
 *                            possibly empty
 * @spec https://spec.matrix.org/v1.19/client-server-api/#mroompower_levels m.room.power_levels
 * @matrix.changed v1.16 From room version 12, room creators have an infinite power level and are not listed in
 *                 {@code users}.
 */
public record PowerLevels(Long ban, Map<String, Long> events, Long eventsDefault, Long invite, Long kick,
        Notifications notifications, Long redact, Long stateDefault, Map<UserId, Long> users, Long usersDefault,
        Map<String, Object> otherProperties) implements StateEventContent {
    /** Creates a PowerLevels value. */
    public PowerLevels {
        events = ModelValues.immutableValue(events);
        users = ModelValues.immutableValue(users);
        otherProperties = otherProperties == null ? Map.of() : ModelValues.immutableValue(otherProperties);
    }

    /** The event type of this content: {@value}. */
    public static final String TYPE = "m.room.power_levels";

    static {
        EventRegistrar.getInstance().registerEvent(TYPE, PowerLevels.class);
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
     * Power levels required to trigger notifications, keyed by notification key.
     *
     * @param room            the level required to trigger an {@code @room} notification; {@code null} for the
     *                            specification default, 50
     * @param otherProperties the levels required for the other notification keys, keyed by notification key; the
     *                            specification allows any key with an integer value. Never {@code null} once decoded,
     *                            possibly empty.
     * @spec https://spec.matrix.org/v1.19/client-server-api/#mroompower_levels m.room.power_levels
     */
    public record Notifications(Integer room, Map<String, Integer> otherProperties) {
        /** Creates a Notifications value. */
        public Notifications {
            otherProperties = ModelValues.immutableValue(otherProperties);
        }

    }
}
