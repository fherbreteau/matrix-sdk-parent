package io.github.fherbreteau.matrix_client.model.events.verification;

import static java.util.Objects.requireNonNull;

import java.time.Instant;
import java.util.List;
import java.util.Map;

import io.github.fherbreteau.matrix_client.model.DeviceId;
import io.github.fherbreteau.matrix_client.model.ModelValues;
import io.github.fherbreteau.matrix_client.model.events.EventContent;
import io.github.fherbreteau.matrix_client.model.events.EventRegistrar;

/**
 * Content of an {@code m.key.verification.request} to-device event, which requests a key verification from the devices
 * of a user. A verification requested in a room uses an {@code m.room.message} with the
 * {@code m.key.verification.request} message type instead.
 *
 * @param fromDevice      the device initiating the request; never {@code null}
 * @param methods         the verification methods the sending device supports, for example {@link #SAS_V1}; never
 *                            {@code null}
 * @param timestamp       when the request was made; the receiver should ignore a request more than 5 minutes in the
 *                            future or more than 10 minutes in the past. Required when sent as a to-device message,
 *                            {@code null} if absent.
 * @param transactionId   the opaque identifier of the verification, unique for the devices involved and shared by all
 *                            the messages of the verification; required when sent as a to-device message, {@code null}
 *                            if absent
 * @param otherProperties the other keys of the content; never {@code null} once decoded, possibly empty
 * @spec https://spec.matrix.org/v1.19/client-server-api/#mkeyverificationrequest m.key.verification.request
 * @spec https://spec.matrix.org/v1.19/client-server-api/#key-verification-framework Key verification framework
 */
public record VerificationRequest(DeviceId fromDevice, List<String> methods, Instant timestamp, String transactionId,
        Map<String, Object> otherProperties) implements EventContent {

    /** The event type of this content: {@value}. */
    public static final String TYPE = "m.key.verification.request";

    static {
        EventRegistrar.getInstance().registerEvent(TYPE, VerificationRequest.class);
    }

    /**
     * Verification method comparing a short authentication string. The set of methods is open.
     *
     * @spec https://spec.matrix.org/v1.19/client-server-api/#short-authentication-string-sas-verification Short
     *       Authentication String (SAS) verification
     */
    public static final String SAS_V1 = "m.sas.v1";

    /**
     * Verification method advertising that the device can show a QR code.
     *
     * @spec https://spec.matrix.org/v1.19/client-server-api/#qr-codes QR codes
     */
    public static final String QR_CODE_SHOW_V1 = "m.qr_code.show.v1";

    /**
     * Verification method advertising that the device can scan a QR code.
     *
     * @spec https://spec.matrix.org/v1.19/client-server-api/#qr-codes QR codes
     */
    public static final String QR_CODE_SCAN_V1 = "m.qr_code.scan.v1";

    /**
     * Verification method confirming that a QR code was scanned, advertised with {@link #QR_CODE_SHOW_V1} or
     * {@link #QR_CODE_SCAN_V1}.
     *
     * @spec https://spec.matrix.org/v1.19/client-server-api/#qr-codes QR codes
     */
    public static final String RECIPROCATE_V1 = "m.reciprocate.v1";

    /**
     * Creates a verification request content.
     *
     * @param fromDevice      the device initiating the request
     * @param methods         the verification methods the sending device supports
     * @param timestamp       when the request was made, or {@code null}
     * @param transactionId   the identifier of the verification, or {@code null}
     * @param otherProperties the other keys of the content
     * @throws NullPointerException if {@code fromDevice} or {@code methods} is {@code null}
     */
    public VerificationRequest {
        requireNonNull(fromDevice);
        methods = ModelValues.immutableValue(requireNonNull(methods));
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
