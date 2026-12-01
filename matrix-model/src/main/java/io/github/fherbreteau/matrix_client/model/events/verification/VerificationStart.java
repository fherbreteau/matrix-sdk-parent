package io.github.fherbreteau.matrix_client.model.events.verification;

import java.util.Map;

import io.github.fherbreteau.matrix_client.model.DeviceId;
import io.github.fherbreteau.matrix_client.model.events.EventContent;
import io.github.fherbreteau.matrix_client.model.events.relation.RelatesTo;

/**
 * Content of an {@code m.key.verification.start} event, which begins a key verification with the chosen method. It is
 * sent as a to-device event or in the room of the request. Sending it without a prior request is deprecated, but must
 * still be handled for to-device verifications.
 * <p>
 * The {@code method} field discriminates the implementations, since the other fields depend on the method:
 * {@link SasV1VerificationStart} for {@value SasV1VerificationStart#METHOD_NAME},
 * {@link ReciprocateV1VerificationStart} for {@value ReciprocateV1VerificationStart#METHOD_NAME}, and
 * {@link UnknownVerificationStart} for any other method, since the set of verification methods is open.
 *
 * @spec https://spec.matrix.org/v1.19/client-server-api/#mkeyverificationstart m.key.verification.start
 * @spec https://spec.matrix.org/v1.19/client-server-api/#key-verification-framework Key verification framework
 */
public sealed interface VerificationStart extends EventContent
        permits SasV1VerificationStart, ReciprocateV1VerificationStart, UnknownVerificationStart {

    /** Event type of the start of a verification. */
    String TYPE = "m.key.verification.start";

    /**
     * Returns the event type of the start of a verification.
     *
     * @return {@value #TYPE}
     */
    @Override
    default String eventType() {
        return TYPE;
    }

    /**
     * Returns the device initiating the verification.
     *
     * @return the device ID; never {@code null}
     */
    DeviceId fromDevice();

    /**
     * Returns the verification method, which selects the implementation.
     *
     * @return the method, for example {@code m.sas.v1}; never {@code null}
     */
    String method();

    /**
     * Returns the {@link RelatesTo#REFERENCE} relationship to the in-room request event ({@code m.relates_to}).
     *
     * @return the relationship; required when sent in a room, {@code null} if absent
     */
    RelatesTo mRelatesTo();

    /**
     * Returns the opaque identifier of the verification.
     *
     * @return the transaction ID, the same as in the request when there was one; required when sent as a to-device
     *         message, {@code null} if absent
     */
    String transactionId();

    /**
     * Returns the keys of the content that match no field of the method.
     *
     * @return the other keys; never {@code null} once decoded, possibly empty
     */
    Map<String, Object> otherProperties();
}
