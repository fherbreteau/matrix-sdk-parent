package io.github.fherbreteau.matrix_client.model.events.verification;

import static java.util.Objects.requireNonNull;

import java.util.Map;

import io.github.fherbreteau.matrix_client.model.DeviceId;
import io.github.fherbreteau.matrix_client.model.ModelValues;
import io.github.fherbreteau.matrix_client.model.events.EventRegistrar;
import io.github.fherbreteau.matrix_client.model.events.relation.RelatesTo;

/**
 * Content of an {@code m.key.verification.start} event with a verification method the specification does not define,
 * for example a custom method with a namespaced name. It holds the fields common to every method; the fields of the
 * method are kept in {@code otherProperties}.
 *
 * @param fromDevice      the device initiating the verification; never {@code null}
 * @param mRelatesTo      the {@link RelatesTo#REFERENCE} relationship to the in-room request event
 *                            ({@code m.relates_to}); required when sent in a room, {@code null} if absent
 * @param method          the verification method, other than {@value SasV1VerificationStart#METHOD_NAME} and
 *                            {@value ReciprocateV1VerificationStart#METHOD_NAME}; never {@code null}
 * @param nextMethod      the method to use next to verify the key of the other user, when {@code method} only verifies
 *                            the key of one user; {@code null} if absent, and always absent when {@code method}
 *                            verifies keys both ways
 * @param transactionId   the opaque identifier of the verification, the same as in the request when there was one;
 *                            required when sent as a to-device message, {@code null} if absent
 * @param otherProperties the other keys of the content, including the fields of the method; never {@code null} once
 *                            decoded
 * @spec https://spec.matrix.org/v1.19/client-server-api/#mkeyverificationstart m.key.verification.start
 */
public record UnknownVerificationStart(DeviceId fromDevice, RelatesTo mRelatesTo, String method, String nextMethod,
        String transactionId, Map<String, Object> otherProperties) implements VerificationStart {

    static {
        EventRegistrar.getInstance().registerVerification(TYPE, null, UnknownVerificationStart.class);
    }

    /**
     * Creates the start of a verification with an unknown method.
     *
     * @param fromDevice      the device initiating the verification
     * @param mRelatesTo      the relationship to the in-room request, or {@code null}
     * @param method          the verification method
     * @param nextMethod      the method to use next, or {@code null}
     * @param transactionId   the identifier of the verification, or {@code null}
     * @param otherProperties the other keys of the content
     * @throws NullPointerException if {@code fromDevice} or {@code method} is {@code null}
     */
    public UnknownVerificationStart {
        requireNonNull(fromDevice);
        requireNonNull(method);
        otherProperties = otherProperties == null ? Map.of() : ModelValues.immutableValue(otherProperties);
    }
}
