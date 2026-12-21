package io.github.fherbreteau.matrix_client.model.events.verification;

import static java.util.Objects.requireNonNull;

import java.util.Map;

import io.github.fherbreteau.matrix_client.model.DeviceId;
import io.github.fherbreteau.matrix_client.model.ModelValues;
import io.github.fherbreteau.matrix_client.model.events.EventRegistrar;
import io.github.fherbreteau.matrix_client.model.events.relation.RelatesTo;

/**
 * Content of an {@code m.key.verification.start} event with the {@code m.reciprocate.v1} method, sent after scanning
 * the QR code of the other device to tell it that the code was scanned and its keys matched.
 *
 * @param fromDevice      the device initiating the verification; never {@code null}
 * @param mRelatesTo      the {@link RelatesTo#REFERENCE} relationship to the in-room request event
 *                            ({@code m.relates_to}); required when sent in a room, {@code null} if absent
 * @param method          the verification method, always {@value #METHOD_NAME}
 * @param secret          the shared secret read from the QR code, encoded in unpadded base64; never {@code null}
 * @param transactionId   the opaque identifier of the verification, the same as in the request when there was one;
 *                            required when sent as a to-device message, {@code null} if absent
 * @param otherProperties the other keys of the content; never {@code null} once decoded, possibly empty
 * @spec https://spec.matrix.org/v1.19/client-server-api/#mkeyverificationstartmreciprocatev1 m.key.verification.start
 *       m.reciprocate.v1
 * @spec https://spec.matrix.org/v1.19/client-server-api/#qr-codes QR codes
 */
public record ReciprocateV1VerificationStart(DeviceId fromDevice, RelatesTo mRelatesTo, String method, String secret,
        String transactionId, Map<String, Object> otherProperties) implements VerificationStart {

    /** Verification method confirming that a QR code was scanned. */
    public static final String METHOD_NAME = "m.reciprocate.v1";

    static {
        EventRegistrar.getInstance().registerVerification(TYPE, METHOD_NAME, ReciprocateV1VerificationStart.class);
    }

    /**
     * Creates the start of a QR code verification.
     *
     * @param fromDevice      the device initiating the verification
     * @param mRelatesTo      the relationship to the in-room request, or {@code null}
     * @param method          the verification method, which must be {@value #METHOD_NAME}
     * @param secret          the shared secret read from the QR code
     * @param transactionId   the identifier of the verification, or {@code null}
     * @param otherProperties the other keys of the content
     * @throws NullPointerException     if {@code fromDevice} or {@code secret} is {@code null}
     * @throws IllegalArgumentException if {@code method} is not {@value #METHOD_NAME}
     */
    public ReciprocateV1VerificationStart {
        requireNonNull(fromDevice);
        if (!METHOD_NAME.equals(method)) {
            throw new IllegalArgumentException("method must be " + METHOD_NAME + ": " + method);
        }
        requireNonNull(secret);
        otherProperties = otherProperties == null ? Map.of() : ModelValues.immutableValue(otherProperties);
    }

    /**
     * Creates the start of a QR code verification, with the {@value #METHOD_NAME} method.
     *
     * @param fromDevice      the device initiating the verification
     * @param mRelatesTo      the relationship to the in-room request, or {@code null}
     * @param secret          the shared secret read from the QR code
     * @param transactionId   the identifier of the verification, or {@code null}
     * @param otherProperties the other keys of the content
     * @throws NullPointerException if {@code fromDevice} or {@code secret} is {@code null}
     */
    public ReciprocateV1VerificationStart(DeviceId fromDevice, RelatesTo mRelatesTo, String secret,
            String transactionId, Map<String, Object> otherProperties) {
        this(fromDevice, mRelatesTo, METHOD_NAME, secret, transactionId, otherProperties);
    }
}
