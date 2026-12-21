package io.github.fherbreteau.matrix_client.model.events.e2ee;

import static java.util.Objects.requireNonNull;

import java.util.Map;

import io.github.fherbreteau.matrix_client.model.ModelValues;
import io.github.fherbreteau.matrix_client.model.events.EventRegistrar;

/**
 * Content of an {@code m.room.encrypted} event encrypted with the {@code m.olm.v1.curve25519-aes-sha2} algorithm (Olm),
 * used for to-device events. The event is encrypted once per recipient device.
 *
 * @param algorithm       the encryption algorithm, always {@value #ALGORITHM_NAME}
 * @param ciphertext      the encrypted payload for each recipient device, keyed by the Curve25519 identity key of the
 *                            device, encoded in unpadded base64; never {@code null}. Each payload decrypts to an
 *                            {@link OlmPayload}.
 * @param senderKey       the Curve25519 identity key of the sending device, encoded in unpadded base64; never
 *                            {@code null}
 * @param otherProperties the other keys of the content; never {@code null} once decoded, possibly empty
 * @spec https://spec.matrix.org/v1.19/client-server-api/#mroomencrypted m.room.encrypted
 * @spec https://spec.matrix.org/v1.19/client-server-api/#molmv1curve25519-aes-sha2 m.olm.v1.curve25519-aes-sha2
 */
public record OlmV1Encrypted(String algorithm, Map<String, CiphertextInfo> ciphertext, String senderKey,
        Map<String, Object> otherProperties) implements Encrypted {

    /** Name of the Olm encryption algorithm. */
    public static final String ALGORITHM_NAME = "m.olm.v1.curve25519-aes-sha2";

    static {
        EventRegistrar.getInstance().registerEncrypted(TYPE, ALGORITHM_NAME, OlmV1Encrypted.class);
    }

    /**
     * Creates the content of an event encrypted with Olm.
     *
     * @param algorithm       the encryption algorithm, which must be {@value #ALGORITHM_NAME}
     * @param ciphertext      the encrypted payload for each recipient device
     * @param senderKey       the Curve25519 identity key of the sending device
     * @param otherProperties the other keys of the content
     * @throws NullPointerException     if {@code ciphertext} or {@code senderKey} is {@code null}
     * @throws IllegalArgumentException if {@code algorithm} is not {@value #ALGORITHM_NAME}
     */
    public OlmV1Encrypted {
        if (!ALGORITHM_NAME.equals(algorithm)) {
            throw new IllegalArgumentException("algorithm must be " + ALGORITHM_NAME + ": " + algorithm);
        }
        ciphertext = ModelValues.immutableValue(requireNonNull(ciphertext));
        requireNonNull(senderKey);
        otherProperties = otherProperties == null ? Map.of() : ModelValues.immutableValue(otherProperties);
    }

    /**
     * Creates the content of an event encrypted with Olm, with the {@value #ALGORITHM_NAME} algorithm.
     *
     * @param ciphertext      the encrypted payload for each recipient device
     * @param senderKey       the Curve25519 identity key of the sending device
     * @param otherProperties the other keys of the content
     * @throws NullPointerException if {@code ciphertext} or {@code senderKey} is {@code null}
     */
    public OlmV1Encrypted(Map<String, CiphertextInfo> ciphertext, String senderKey,
            Map<String, Object> otherProperties) {
        this(ALGORITHM_NAME, ciphertext, senderKey, otherProperties);
    }

    /**
     * Encrypted payload of an Olm event for one recipient device.
     *
     * @param body the encrypted Olm message body, encoded in base64; {@code null} if absent
     * @param type the type of the Olm message: {@value #PRE_KEY} for a pre-key message, sent until the session has
     *                 received a message, {@value #NORMAL} for a normal message; {@code null} if absent
     * @spec https://spec.matrix.org/v1.19/client-server-api/#molmv1curve25519-aes-sha2 m.olm.v1.curve25519-aes-sha2
     */
    public record CiphertextInfo(String body, Integer type) {

        /** Olm message type of a pre-key message, which can create a new Olm session. */
        public static final int PRE_KEY = 0;

        /** Olm message type of a normal message, which can only be decrypted with an existing session. */
        public static final int NORMAL = 1;
    }
}
