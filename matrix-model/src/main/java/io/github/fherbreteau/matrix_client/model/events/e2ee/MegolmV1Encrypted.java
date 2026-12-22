package io.github.fherbreteau.matrix_client.model.events.e2ee;

import static java.util.Objects.requireNonNull;

import java.util.Map;

import io.github.fherbreteau.matrix_client.model.DeviceId;
import io.github.fherbreteau.matrix_client.model.ModelValues;
import io.github.fherbreteau.matrix_client.model.events.EventRegistrar;
import io.github.fherbreteau.matrix_client.model.events.relation.RelatesTo;

/**
 * Content of an {@code m.room.encrypted} event encrypted with the {@code m.megolm.v1.aes-sha2} algorithm (Megolm), used
 * for room events. The decrypted payload is an object holding the {@code type} and {@code content} of the real event,
 * and the {@code room_id} of the room.
 *
 * @param algorithm       the encryption algorithm, always {@value #ALGORITHM_NAME}
 * @param ciphertext      the encrypted payload, encoded in base64; never {@code null}
 * @param deviceId        the ID of the sending device; {@code null} if absent. Deprecated: it must still be sent, but
 *                            must not be read nor used to find the session.
 * @param mRelatesTo      the relationship of the event to another event ({@code m.relates_to}), sent in the cleartext
 *                            content so that the server can aggregate relations; {@code null} if absent. A copy in the
 *                            decrypted payload must be ignored.
 * @param senderKey       the Curve25519 identity key of the sending device; {@code null} if absent. Deprecated: it must
 *                            still be sent, but must not be read nor used to find the session.
 * @param sessionId       the ID of the Megolm session used to encrypt the event; never {@code null}
 * @param otherProperties the other keys of the content; never {@code null} once decoded, possibly empty
 * @spec https://spec.matrix.org/v1.19/client-server-api/#mroomencrypted m.room.encrypted
 * @spec https://spec.matrix.org/v1.19/client-server-api/#mmegolmv1aes-sha2 m.megolm.v1.aes-sha2
 * @spec https://spec.matrix.org/v1.19/client-server-api/#forming-relationships-between-events Forming relationships
 *       between events
 */
public record MegolmV1Encrypted(String algorithm, String ciphertext, DeviceId deviceId, RelatesTo mRelatesTo,
        String senderKey, String sessionId, Map<String, Object> otherProperties) implements Encrypted {

    /** Name of the Megolm encryption algorithm. */
    public static final String ALGORITHM_NAME = "m.megolm.v1.aes-sha2";

    static {
        EventRegistrar.getInstance().registerEncrypted(TYPE, ALGORITHM_NAME, MegolmV1Encrypted.class);
    }

    /**
     * Creates the content of an event encrypted with Megolm.
     *
     * @param algorithm       the encryption algorithm, which must be {@value #ALGORITHM_NAME}
     * @param ciphertext      the encrypted payload
     * @param deviceId        the ID of the sending device, or {@code null}
     * @param mRelatesTo      the relationship to another event, or {@code null}
     * @param senderKey       the Curve25519 identity key of the sending device, or {@code null}
     * @param sessionId       the ID of the Megolm session
     * @param otherProperties the other keys of the content
     * @throws NullPointerException     if {@code ciphertext} or {@code sessionId} is {@code null}
     * @throws IllegalArgumentException if {@code algorithm} is not {@value #ALGORITHM_NAME}
     */
    public MegolmV1Encrypted {
        if (!ALGORITHM_NAME.equals(algorithm)) {
            throw new IllegalArgumentException("algorithm must be " + ALGORITHM_NAME + ": " + algorithm);
        }
        requireNonNull(ciphertext);
        requireNonNull(sessionId);
        otherProperties = otherProperties == null ? Map.of() : ModelValues.immutableValue(otherProperties);
    }

    /**
     * Creates the content of an event encrypted with Megolm, with the {@value #ALGORITHM_NAME} algorithm.
     *
     * @param ciphertext      the encrypted payload
     * @param deviceId        the ID of the sending device, or {@code null}
     * @param mRelatesTo      the relationship to another event, or {@code null}
     * @param senderKey       the Curve25519 identity key of the sending device, or {@code null}
     * @param sessionId       the ID of the Megolm session
     * @param otherProperties the other keys of the content
     * @throws NullPointerException if {@code ciphertext} or {@code sessionId} is {@code null}
     */
    public MegolmV1Encrypted(String ciphertext, DeviceId deviceId, RelatesTo mRelatesTo, String senderKey,
            String sessionId, Map<String, Object> otherProperties) {
        this(ALGORITHM_NAME, ciphertext, deviceId, mRelatesTo, senderKey, sessionId, otherProperties);
    }
}
