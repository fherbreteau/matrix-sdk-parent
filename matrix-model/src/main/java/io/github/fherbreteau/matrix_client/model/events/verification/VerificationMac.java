package io.github.fherbreteau.matrix_client.model.events.verification;

import static java.util.Objects.requireNonNull;

import java.util.Map;

import io.github.fherbreteau.matrix_client.model.ModelValues;
import io.github.fherbreteau.matrix_client.model.e2ee.KeyId;
import io.github.fherbreteau.matrix_client.model.events.EventContent;
import io.github.fherbreteau.matrix_client.model.events.EventRegistrar;
import io.github.fherbreteau.matrix_client.model.events.relation.RelatesTo;

/**
 * Content of an {@code m.key.verification.mac} event, which sends the MAC of the keys the device wants the other user
 * to verify, at the end of a SAS verification. The MACs are calculated with the method chosen in the
 * {@code m.key.verification.accept} event.
 *
 * @param keys            the MAC of the comma-separated, sorted list of the key IDs of {@code mac}, encoded in unpadded
 *                            base64; never {@code null}
 * @param mRelatesTo      the {@link RelatesTo#REFERENCE} relationship to the in-room request event
 *                            ({@code m.relates_to}); required when sent in a room, {@code null} if absent
 * @param mac             the MAC of each key to verify, encoded in unpadded base64, keyed by key ID, for example
 *                            {@code ed25519:<device ID>} for a device key and {@code ed25519:<public key>} for the
 *                            master cross-signing key; never {@code null}
 * @param transactionId   the identifier of the verification, the same as in the start event; required when sent as a
 *                            to-device message, {@code null} if absent
 * @param otherProperties the other keys of the content; never {@code null} once decoded, possibly empty
 * @spec https://spec.matrix.org/v1.19/client-server-api/#mkeyverificationmac m.key.verification.mac
 * @spec https://spec.matrix.org/v1.19/client-server-api/#mac-calculation MAC calculation
 */
public record VerificationMac(String keys, RelatesTo mRelatesTo, Map<KeyId, String> mac, String transactionId,
        Map<String, Object> otherProperties) implements EventContent {

    /** The event type of this content: {@value}. */
    public static final String TYPE = "m.key.verification.mac";

    static {
        EventRegistrar.getInstance().registerEvent(TYPE, VerificationMac.class);
    }

    /**
     * Creates a verification MAC content.
     *
     * @param keys            the MAC of the list of key IDs
     * @param mRelatesTo      the relationship to the in-room request, or {@code null}
     * @param mac             the MAC of each key to verify
     * @param transactionId   the identifier of the verification, or {@code null}
     * @param otherProperties the other keys of the content
     * @throws NullPointerException if {@code keys} or {@code mac} is {@code null}
     */
    public VerificationMac {
        requireNonNull(keys);
        mac = ModelValues.immutableValue(requireNonNull(mac));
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
