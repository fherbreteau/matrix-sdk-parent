package io.github.fherbreteau.matrix_client.model.events.verification;

import io.github.fherbreteau.matrix_client.model.ModelValues;
import static java.util.Objects.requireNonNull;

import java.util.List;
import java.util.Map;

import io.github.fherbreteau.matrix_client.model.DeviceId;
import io.github.fherbreteau.matrix_client.model.events.EventRegistrar;
import io.github.fherbreteau.matrix_client.model.events.relation.RelatesTo;

/**
 * Content of an {@code m.key.verification.start} event with the {@code m.sas.v1} method, which begins a short
 * authentication string (SAS) verification and lists the options the sending device supports. The other device chooses
 * among them in its {@code m.key.verification.accept} event.
 *
 * @param fromDevice                 the device initiating the verification; never {@code null}
 * @param hashes                     the hash methods the sending device supports, which must include {@code sha256};
 *                                       never {@code null}
 * @param keyAgreementProtocols      the key agreement protocols the sending device supports, which should include
 *                                       {@code curve25519-hkdf-sha256}; never {@code null}
 * @param mRelatesTo                 the {@link RelatesTo#REFERENCE} relationship to the in-room request event
 *                                       ({@code m.relates_to}); required when sent in a room, {@code null} if absent
 * @param messageAuthenticationCodes the message authentication code methods the sending device supports, which must
 *                                       include {@code hkdf-hmac-sha256.v2} and should include the deprecated
 *                                       {@code hkdf-hmac-sha256}; never {@code null}
 * @param method                     the verification method, always {@value #METHOD_NAME}
 * @param shortAuthenticationString  the SAS methods the sending device and its user support, which must include
 *                                       {@link ShortAuthenticationString#DECIMAL}; never {@code null}
 * @param transactionId              the opaque identifier of the verification, the same as in the request when there
 *                                       was one; required when sent as a to-device message, {@code null} if absent
 * @param otherProperties            the other keys of the content; never {@code null} once decoded, possibly empty
 * @spec https://spec.matrix.org/v1.19/client-server-api/#mkeyverificationstartmsasv1 m.key.verification.start with
 *       method: m.sas.v1
 * @spec https://spec.matrix.org/v1.19/client-server-api/#short-authentication-string-sas-verification Short
 *       Authentication String (SAS) verification
 */
public record SasV1VerificationStart(DeviceId fromDevice, List<String> hashes, List<String> keyAgreementProtocols,
        RelatesTo mRelatesTo, List<String> messageAuthenticationCodes, String method,
        List<ShortAuthenticationString> shortAuthenticationString, String transactionId,
        Map<String, Object> otherProperties) implements VerificationStart {

    /** Verification method of a SAS verification. */
    public static final String METHOD_NAME = "m.sas.v1";

    static {
        EventRegistrar.getInstance().registerVerification(TYPE, METHOD_NAME, SasV1VerificationStart.class);
    }

    /**
     * Creates the start of a SAS verification.
     *
     * @param fromDevice                 the device initiating the verification
     * @param hashes                     the hash methods the sending device supports
     * @param keyAgreementProtocols      the key agreement protocols the sending device supports
     * @param mRelatesTo                 the relationship to the in-room request, or {@code null}
     * @param messageAuthenticationCodes the message authentication code methods the sending device supports
     * @param method                     the verification method, which must be {@value #METHOD_NAME}
     * @param shortAuthenticationString  the SAS methods the sending device supports
     * @param transactionId              the identifier of the verification, or {@code null}
     * @param otherProperties            the other keys of the content
     * @throws NullPointerException     if {@code fromDevice}, {@code hashes}, {@code keyAgreementProtocols},
     *                                      {@code messageAuthenticationCodes} or {@code shortAuthenticationString} is
     *                                      {@code null}
     * @throws IllegalArgumentException if {@code method} is not {@value #METHOD_NAME}
     */
    public SasV1VerificationStart {
        hashes = ModelValues.immutableValue(hashes);
        keyAgreementProtocols = ModelValues.immutableValue(keyAgreementProtocols);
        messageAuthenticationCodes = ModelValues.immutableValue(messageAuthenticationCodes);
        shortAuthenticationString = ModelValues.immutableValue(shortAuthenticationString);
        otherProperties = ModelValues.immutableValue(otherProperties);

        requireNonNull(fromDevice);
        requireNonNull(hashes);
        requireNonNull(keyAgreementProtocols);
        requireNonNull(messageAuthenticationCodes);
        if (!METHOD_NAME.equals(method)) {
            throw new IllegalArgumentException("method must be " + METHOD_NAME + ": " + method);
        }
        requireNonNull(shortAuthenticationString);
    }

    /**
     * Creates the start of a SAS verification, with the {@value #METHOD_NAME} method.
     *
     * @param fromDevice                 the device initiating the verification
     * @param hashes                     the hash methods the sending device supports
     * @param keyAgreementProtocols      the key agreement protocols the sending device supports
     * @param mRelatesTo                 the relationship to the in-room request, or {@code null}
     * @param messageAuthenticationCodes the message authentication code methods the sending device supports
     * @param shortAuthenticationString  the SAS methods the sending device supports
     * @param transactionId              the identifier of the verification, or {@code null}
     * @param otherProperties            the other keys of the content
     * @throws NullPointerException if {@code fromDevice}, {@code hashes}, {@code keyAgreementProtocols},
     *                                  {@code messageAuthenticationCodes} or {@code shortAuthenticationString} is
     *                                  {@code null}
     */
    public SasV1VerificationStart(DeviceId fromDevice, List<String> hashes, List<String> keyAgreementProtocols,
            RelatesTo mRelatesTo, List<String> messageAuthenticationCodes,
            List<ShortAuthenticationString> shortAuthenticationString, String transactionId,
            Map<String, Object> otherProperties) {
        this(fromDevice, hashes, keyAgreementProtocols, mRelatesTo, messageAuthenticationCodes, METHOD_NAME,
                shortAuthenticationString, transactionId, otherProperties);
    }
}
