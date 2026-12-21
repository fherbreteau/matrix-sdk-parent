package io.github.fherbreteau.matrix_client.model.events.verification;

import static java.util.Objects.requireNonNull;

import java.util.Map;

import io.github.fherbreteau.matrix_client.model.ModelValues;
import io.github.fherbreteau.matrix_client.model.events.EventContent;
import io.github.fherbreteau.matrix_client.model.events.EventRegistrar;
import io.github.fherbreteau.matrix_client.model.events.relation.RelatesTo;

/**
 * Content of an {@code m.key.verification.key} event, which sends the ephemeral public key of the device to the other
 * device during a SAS verification.
 *
 * @param key             the ephemeral public key of the device, encoded in unpadded base64; never {@code null}
 * @param mRelatesTo      the {@link RelatesTo#REFERENCE} relationship to the in-room request event
 *                            ({@code m.relates_to}); required when sent in a room, {@code null} if absent
 * @param transactionId   the identifier of the verification, the same as in the start event; required when sent as a
 *                            to-device message, {@code null} if absent
 * @param otherProperties the other keys of the content; never {@code null} once decoded, possibly empty
 * @spec https://spec.matrix.org/v1.19/client-server-api/#mkeyverificationkey m.key.verification.key
 * @spec https://spec.matrix.org/v1.19/client-server-api/#short-authentication-string-sas-verification Short
 *       Authentication String (SAS) verification
 */
public record VerificationKey(String key, RelatesTo mRelatesTo, String transactionId,
        Map<String, Object> otherProperties) implements EventContent {

    /** The event type of this content: {@value}. */
    public static final String TYPE = "m.key.verification.key";

    static {
        EventRegistrar.getInstance().registerEvent(TYPE, VerificationKey.class);
    }

    /**
     * Creates a verification key content.
     *
     * @param key             the ephemeral public key of the device
     * @param mRelatesTo      the relationship to the in-room request, or {@code null}
     * @param transactionId   the identifier of the verification, or {@code null}
     * @param otherProperties the other keys of the content
     * @throws NullPointerException if {@code key} is {@code null}
     */
    public VerificationKey {
        requireNonNull(key);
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
