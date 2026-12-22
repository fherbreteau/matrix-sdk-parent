package io.github.fherbreteau.matrix_client.model.events.state.room;

import static java.util.Objects.requireNonNull;

import java.time.Duration;
import java.util.Map;

import io.github.fherbreteau.matrix_client.model.ModelValues;
import io.github.fherbreteau.matrix_client.model.events.EventRegistrar;
import io.github.fherbreteau.matrix_client.model.events.state.StateEventContent;
import io.github.fherbreteau.matrix_client.model.room.RoomEncryptionAlgorithm;

/**
 * Content of an {@code m.room.encryption} state event, which enables end-to-end encryption in the room and sets how
 * messages sent in it are encrypted. The state key is empty.
 * <p>
 * Clients must rotate their outgoing Megolm session when it has been used for longer than {@code rotation_period_ms},
 * or for more messages than {@code rotation_period_msgs} (or an appropriate default when absent), among other cases.
 *
 * @param algorithm          the encryption algorithm of the messages sent in the room; never {@code null}
 * @param rotationPeriodMs   how long a session should be used before it is changed ({@code rotation_period_ms},
 *                               milliseconds in JSON); {@code null} when absent, the recommended default being one week
 *                               ({@code 604800000} ms)
 * @param rotationPeriodMsgs how many messages should be sent before the session is changed
 *                               ({@code rotation_period_msgs}); {@code null} when absent, the recommended default being
 *                               100
 * @param otherProperties    the keys of the content that match no other component; never {@code null} once decoded,
 *                               possibly empty
 * @spec https://spec.matrix.org/v1.19/client-server-api/#mroomencryption m.room.encryption
 */
public record Encryption(RoomEncryptionAlgorithm algorithm, Duration rotationPeriodMs, Long rotationPeriodMsgs,
        Map<String, Object> otherProperties) implements StateEventContent {

    /** The event type of this content: {@value}. */
    public static final String TYPE = "m.room.encryption";

    static {
        EventRegistrar.getInstance().registerEvent(TYPE, Encryption.class);
    }

    /**
     * Creates the content of an encryption event.
     *
     * @param algorithm          the encryption algorithm of the messages sent in the room
     * @param rotationPeriodMs   how long a session should be used before it is changed, or {@code null}
     * @param rotationPeriodMsgs how many messages should be sent before the session is changed, or {@code null}
     * @param otherProperties    the keys of the content that match no other component
     * @throws NullPointerException if {@code algorithm} is {@code null}
     */
    public Encryption {
        requireNonNull(algorithm);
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
