package io.github.fherbreteau.matrix_client.model.events.verification;

import static java.util.Objects.requireNonNull;

import java.util.Map;

import io.github.fherbreteau.matrix_client.model.ModelValues;
import io.github.fherbreteau.matrix_client.model.events.EventContent;
import io.github.fherbreteau.matrix_client.model.events.EventRegistrar;
import io.github.fherbreteau.matrix_client.model.events.relation.RelatesTo;

/**
 * Content of an {@code m.key.verification.cancel} event, which cancels a key verification or a verification request. It
 * is sent as a to-device event or in the room of the request. Clients must avoid error loops: they do not answer a
 * cancellation they did not expect with another cancellation.
 *
 * @param code            the reason of the cancellation, for example {@link #USER}; codes not defined by the
 *                            specification use the Java package naming convention. Never {@code null}.
 * @param mRelatesTo      the {@link RelatesTo#REFERENCE} relationship to the in-room request event
 *                            ({@code m.relates_to}); required when sent in a room, {@code null} if absent
 * @param reason          a human-readable description of {@code code}, to use only when the code is not understood;
 *                            never {@code null}
 * @param transactionId   the identifier of the verification or request; required when sent as a to-device message,
 *                            {@code null} if absent
 * @param otherProperties the other keys of the content; never {@code null} once decoded, possibly empty
 * @spec https://spec.matrix.org/v1.19/client-server-api/#mkeyverificationcancel m.key.verification.cancel
 * @spec https://spec.matrix.org/v1.19/client-server-api/#key-verification-framework Key verification framework
 */
public record VerificationCancel(String code, RelatesTo mRelatesTo, String reason, String transactionId,
        Map<String, Object> otherProperties) implements EventContent {

    /** The event type of this content: {@value}. */
    public static final String TYPE = "m.key.verification.cancel";

    static {
        EventRegistrar.getInstance().registerEvent(TYPE, VerificationCancel.class);
    }

    /** The user cancelled the verification, or rejected the request. */
    public static final String USER = "m.user";

    /** The verification timed out. */
    public static final String TIMEOUT = "m.timeout";

    /** The device does not know the transaction ID. */
    public static final String UNKNOWN_TRANSACTION = "m.unknown_transaction";

    /**
     * The device does not know how to handle the requested method, or the devices cannot agree on the key agreement,
     * hash, MAC or SAS method.
     */
    public static final String UNKNOWN_METHOD = "m.unknown_method";

    /** The device received a message it did not expect, typically out of order. */
    public static final String UNEXPECTED_MESSAGE = "m.unexpected_message";

    /** The key was not verified. */
    public static final String KEY_MISMATCH = "m.key_mismatch";

    /** The verified user is not the expected one. */
    public static final String USER_MISMATCH = "m.user_mismatch";

    /** The message received was invalid. */
    public static final String INVALID_MESSAGE = "m.invalid_message";

    /** The request was accepted by another device; the device receiving this code can ignore the request. */
    public static final String ACCEPTED = "m.accepted";

    /**
     * The hash commitment of a SAS verification did not match.
     *
     * @spec https://spec.matrix.org/v1.19/client-server-api/#verification-messages-specific-to-sas Verification
     *       messages specific to SAS
     */
    public static final String MISMATCHED_COMMITMENT = "m.mismatched_commitment";

    /**
     * The short authentication strings of a SAS verification did not match.
     *
     * @spec https://spec.matrix.org/v1.19/client-server-api/#verification-messages-specific-to-sas Verification
     *       messages specific to SAS
     */
    public static final String MISMATCHED_SAS = "m.mismatched_sas";

    /**
     * Creates a verification cancel content.
     *
     * @param code            the reason of the cancellation
     * @param mRelatesTo      the relationship to the in-room request, or {@code null}
     * @param reason          a human-readable description of the code
     * @param transactionId   the identifier of the verification, or {@code null}
     * @param otherProperties the other keys of the content
     * @throws NullPointerException if {@code code} or {@code reason} is {@code null}
     */
    public VerificationCancel {
        requireNonNull(code);
        requireNonNull(reason);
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
