package io.github.fherbreteau.matrix_client.model.events.e2ee;

import io.github.fherbreteau.matrix_client.model.ModelValues;
import static java.util.Objects.requireNonNull;

import java.util.Map;

import io.github.fherbreteau.matrix_client.model.UserId;
import io.github.fherbreteau.matrix_client.model.e2ee.DeviceKeys;
import io.github.fherbreteau.matrix_client.model.events.EventMapper;

/**
 * Plaintext payload of an event encrypted with Olm, obtained by decrypting one entry of
 * {@link OlmV1Encrypted#ciphertext()}. It holds the type and content of the real event, and the identities the
 * recipient must check: the {@code sender} must match the sender of the encrypted event, and the keys must match those
 * of the Olm session.
 * <p>
 * This is not an event content: it is the decrypted form of an {@link OlmV1Encrypted} content.
 *
 * @param content          the raw content of the real event, converted with the {@link EventMapper} and {@code type};
 *                             never {@code null}
 * @param keys             the signing keys of the sender; never {@code null}
 * @param recipient        the user the event is intended for; never {@code null}
 * @param recipientKeys    the signing keys of the recipient; never {@code null}
 * @param sender           the user who sent the event; never {@code null}
 * @param senderDeviceKeys the device keys of the sending device; {@code null} if absent. Required in the payload of an
 *                             {@code m.room_key_bundle} event. Added in Matrix v1.15.
 * @param type             the type of the real event, for example {@code m.room_key}; never {@code null}
 * @matrix.changed v1.15 Adds sender device keys to the payload.
 * @spec https://spec.matrix.org/v1.19/client-server-api/#definition-olmpayload OlmPayload
 * @spec https://spec.matrix.org/v1.19/client-server-api/#molmv1curve25519-aes-sha2 m.olm.v1.curve25519-aes-sha2
 * @spec https://spec.matrix.org/v1.19/client-server-api/#validation-of-incoming-decrypted-events Validation of incoming
 *       decrypted events
 */
public record OlmPayload(Map<String, Object> content, SigningKeys keys, UserId recipient, SigningKeys recipientKeys,
        UserId sender, DeviceKeys senderDeviceKeys, String type) {

    /**
     * Creates an Olm plaintext payload.
     *
     * @param content          the raw content of the real event
     * @param keys             the signing keys of the sender
     * @param recipient        the user the event is intended for
     * @param recipientKeys    the signing keys of the recipient
     * @param sender           the user who sent the event
     * @param senderDeviceKeys the device keys of the sending device, or {@code null}
     * @param type             the type of the real event
     * @throws NullPointerException if any component other than {@code senderDeviceKeys} is {@code null}
     */
    public OlmPayload {
        content = ModelValues.immutableValue(content);

        requireNonNull(content);
        requireNonNull(keys);
        requireNonNull(recipient);
        requireNonNull(recipientKeys);
        requireNonNull(sender);
        requireNonNull(type);
    }

    /**
     * Public signing keys of a device, in an Olm payload.
     *
     * @param ed25519 the Ed25519 public key, encoded in unpadded base64; never {@code null}
     * @spec https://spec.matrix.org/v1.19/client-server-api/#definition-olmpayload OlmPayload
     */
    public record SigningKeys(String ed25519) {

        /**
         * Creates signing keys.
         *
         * @param ed25519 the Ed25519 public key
         * @throws NullPointerException if {@code ed25519} is {@code null}
         */
        public SigningKeys {
            requireNonNull(ed25519);
        }
    }
}
