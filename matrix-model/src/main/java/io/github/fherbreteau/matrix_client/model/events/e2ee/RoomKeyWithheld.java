package io.github.fherbreteau.matrix_client.model.events.e2ee;

import static java.util.Objects.requireNonNull;

import java.util.Map;

import io.github.fherbreteau.matrix_client.model.ModelValues;
import io.github.fherbreteau.matrix_client.model.RoomId;
import io.github.fherbreteau.matrix_client.model.events.EventContent;
import io.github.fherbreteau.matrix_client.model.events.EventRegistrar;

/**
 * Content of an {@code m.room_key.withheld} to-device event, which tells the recipient that the sender does not share a
 * room key with it, and why.
 * <p>
 * In most cases the event refers to one room key. When the sender cannot establish an Olm session with the recipient
 * ({@link #NO_OLM}), it sends a single event without {@code room_id} nor {@code session_id}, which applies to every
 * session sent before it.
 *
 * @param algorithm       the encryption algorithm of the key this event is about; never {@code null}
 * @param code            the machine-readable reason why the key was not sent, for example {@link #UNVERIFIED}; codes
 *                            starting with {@code m.} are reserved for the specification, custom codes use the Java
 *                            package naming convention. Never {@code null}.
 * @param reason          the human-readable reason why the key was not sent, to use only when {@code code} is not
 *                            understood; {@code null} if absent
 * @param roomId          the room of the key this event is about; required unless {@code code} is {@link #NO_OLM},
 *                            {@code null} if absent
 * @param senderKey       the Curve25519 key of the sending device, encoded in unpadded base64; never {@code null}
 * @param sessionId       the ID of the session of the key this event is about; required unless {@code code} is
 *                            {@link #NO_OLM}, {@code null} if absent
 * @param otherProperties the other keys of the content; never {@code null} once decoded, possibly empty
 * @spec https://spec.matrix.org/v1.19/client-server-api/#mroom_keywithheld m.room_key.withheld
 * @spec https://spec.matrix.org/v1.19/client-server-api/#reporting-that-decryption-keys-are-withheld Reporting that
 *       decryption keys are withheld
 */
public record RoomKeyWithheld(RoomKeyAlgorithm algorithm, String code, String reason, RoomId roomId, String senderKey,
        String sessionId, Map<String, Object> otherProperties) implements EventContent {

    /** The event type of this content: {@value}. */
    public static final String TYPE = "m.room_key.withheld";

    static {
        EventRegistrar.getInstance().registerEvent(TYPE, RoomKeyWithheld.class);
    }

    /** Code sent when the user or device was blacklisted. */
    public static final String BLACKLISTED = "m.blacklisted";

    /** Code sent when the user or device was not verified, and the sender only shares keys with verified ones. */
    public static final String UNVERIFIED = "m.unverified";

    /**
     * Code sent when the user or device is not allowed to have the key, for example because it was not in the room when
     * the message was sent.
     */
    public static final String UNAUTHORISED = "m.unauthorised";

    /** Code sent in reply to a key request when the device does not have the requested key. */
    public static final String UNAVAILABLE = "m.unavailable";

    /** Code sent when no Olm session could be established; the event then has no room ID nor session ID. */
    public static final String NO_OLM = "m.no_olm";

    /**
     * Code used in a room key bundle when the room key was not marked as shareable by its sender. Clients should not
     * use it in an {@code m.room_key.withheld} event.
     *
     * @matrix.added v1.19
     * @spec https://spec.matrix.org/v1.19/client-server-api/#shareable-encryption-sessions Shareable encryption
     *       sessions
     */
    public static final String HISTORY_NOT_SHARED = "m.history_not_shared";

    /**
     * Creates a withheld room key content.
     *
     * @param algorithm       the encryption algorithm of the key
     * @param code            the machine-readable reason
     * @param reason          the human-readable reason, or {@code null}
     * @param roomId          the room of the key, or {@code null}
     * @param senderKey       the Curve25519 key of the sending device
     * @param sessionId       the ID of the session, or {@code null}
     * @param otherProperties the other keys of the content
     * @throws NullPointerException if {@code algorithm}, {@code code} or {@code senderKey} is {@code null}
     */
    public RoomKeyWithheld {
        requireNonNull(algorithm);
        requireNonNull(code);
        requireNonNull(senderKey);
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
