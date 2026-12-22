package io.github.fherbreteau.matrix_client.model.events.e2ee;

import static java.util.Objects.requireNonNull;

import java.util.List;
import java.util.Map;

import io.github.fherbreteau.matrix_client.model.ModelValues;
import io.github.fherbreteau.matrix_client.model.RoomId;
import io.github.fherbreteau.matrix_client.model.events.EventContent;
import io.github.fherbreteau.matrix_client.model.events.EventRegistrar;

/**
 * Content of an {@code m.forwarded_room_key} to-device event, which forwards a room key to another device, usually in
 * reply to an {@code m.room_key_request}. It is sent encrypted as an {@code m.room.encrypted} event using Olm.
 *
 * @param algorithm                    the encryption algorithm the key is used with, for example
 *                                         {@code m.megolm.v1.aes-sha2}; never {@code null}
 * @param forwardingCurve25519KeyChain the Curve25519 keys of the devices the key was forwarded through: empty when the
 *                                         key is first forwarded, and each forwarding device appends the previous
 *                                         sender; never {@code null}
 * @param roomId                       the room where the key is used; never {@code null}
 * @param senderClaimedEd25519Key      the Ed25519 key of the device that created the session, as claimed by the
 *                                         forwarding device: it cannot be trusted without device verification; never
 *                                         {@code null}
 * @param senderKey                    the Curve25519 key of the device that created the session; never {@code null}
 * @param sessionId                    the ID of the session the key is for; never {@code null}
 * @param sessionKey                   the key of the session; never {@code null}
 * @param withheld                     present when the key cannot decrypt every message of the session because part of
 *                                         it was withheld from the forwarding device; {@code null} if absent
 * @param otherProperties              the other keys of the content; never {@code null} once decoded, possibly empty
 * @spec https://spec.matrix.org/v1.19/client-server-api/#mforwarded_room_key m.forwarded_room_key
 * @spec https://spec.matrix.org/v1.19/client-server-api/#key-requests Key requests
 */
public record ForwardedRoomKey(String algorithm, List<String> forwardingCurve25519KeyChain, RoomId roomId,
        String senderClaimedEd25519Key, String senderKey, String sessionId, String sessionKey, Withheld withheld,
        Map<String, Object> otherProperties) implements EventContent {

    /** The event type of this content: {@value}. */
    public static final String TYPE = "m.forwarded_room_key";

    static {
        EventRegistrar.getInstance().registerEvent(TYPE, ForwardedRoomKey.class);
    }

    /**
     * Creates a forwarded room key content.
     *
     * @param algorithm                    the encryption algorithm the key is used with
     * @param forwardingCurve25519KeyChain the Curve25519 keys of the forwarding devices
     * @param roomId                       the room where the key is used
     * @param senderClaimedEd25519Key      the claimed Ed25519 key of the device that created the session
     * @param senderKey                    the Curve25519 key of the device that created the session
     * @param sessionId                    the ID of the session
     * @param sessionKey                   the key of the session
     * @param withheld                     why part of the session was withheld, or {@code null}
     * @param otherProperties              the other keys of the content
     * @throws NullPointerException if any component other than {@code withheld} and {@code otherProperties} is
     *                                  {@code null}
     */
    public ForwardedRoomKey {
        requireNonNull(algorithm);
        forwardingCurve25519KeyChain = ModelValues.immutableValue(requireNonNull(forwardingCurve25519KeyChain));
        requireNonNull(roomId);
        requireNonNull(senderClaimedEd25519Key);
        requireNonNull(senderKey);
        requireNonNull(sessionId);
        requireNonNull(sessionKey);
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
     * Indicates that part of a forwarded session was withheld from the forwarding device. It copies the {@code code}
     * and {@code reason} of the {@code m.room_key.withheld} event received by the forwarding device.
     * <p>
     * The specification types this object without listing its properties, and only says that it must include
     * {@code code} and {@code reason}; neither is checked, and any other key is kept in {@code otherProperties}.
     *
     * @param code            the machine-readable reason, see {@link RoomKeyWithheld#code()}; {@code null} if absent
     * @param reason          the human-readable reason, see {@link RoomKeyWithheld#reason()}; {@code null} if absent
     * @param otherProperties the other keys of the object; never {@code null} once decoded, possibly empty
     * @spec https://spec.matrix.org/v1.19/client-server-api/#reporting-that-decryption-keys-are-withheld Reporting that
     *       decryption keys are withheld
     */
    public record Withheld(String code, String reason, Map<String, Object> otherProperties) {
        /** Creates a Withheld value. */
        public Withheld {
            otherProperties = otherProperties == null ? Map.of() : ModelValues.immutableValue(otherProperties);
        }

    }
}
