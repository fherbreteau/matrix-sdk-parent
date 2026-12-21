package io.github.fherbreteau.matrix_client.model.events.verification;

import static java.util.Objects.requireNonNull;

import java.util.List;
import java.util.Map;

import io.github.fherbreteau.matrix_client.model.DeviceId;
import io.github.fherbreteau.matrix_client.model.ModelValues;
import io.github.fherbreteau.matrix_client.model.events.EventContent;
import io.github.fherbreteau.matrix_client.model.events.EventRegistrar;
import io.github.fherbreteau.matrix_client.model.events.relation.RelatesTo;

/**
 * Content of an {@code m.key.verification.ready} event, which accepts a key verification request. It is sent as a
 * to-device event or in the room of the request.
 *
 * @param fromDevice      the device accepting the request; never {@code null}
 * @param mRelatesTo      the {@link RelatesTo#REFERENCE} relationship to the in-room request event
 *                            ({@code m.relates_to}), whose {@code relType} can only be {@link RelatesTo#REFERENCE};
 *                            required when sent in a room, {@code null} if absent
 * @param methods         the verification methods the sending device supports, among those of the request, for example
 *                            {@link VerificationRequest#SAS_V1}; never {@code null}
 * @param transactionId   the identifier of the verification, as given in the request; required when sent as a to-device
 *                            message, {@code null} if absent
 * @param otherProperties the other keys of the content; never {@code null} once decoded, possibly empty
 * @spec https://spec.matrix.org/v1.19/client-server-api/#mkeyverificationready m.key.verification.ready
 * @spec https://spec.matrix.org/v1.19/client-server-api/#key-verification-framework Key verification framework
 */
public record VerificationReady(DeviceId fromDevice, RelatesTo mRelatesTo, List<String> methods, String transactionId,
        Map<String, Object> otherProperties) implements EventContent {

    /** The event type of this content: {@value}. */
    public static final String TYPE = "m.key.verification.ready";

    static {
        EventRegistrar.getInstance().registerEvent(TYPE, VerificationReady.class);
    }

    /**
     * Creates a verification ready content.
     *
     * @param fromDevice      the device accepting the request
     * @param mRelatesTo      the relationship to the in-room request, or {@code null}
     * @param methods         the verification methods the sending device supports
     * @param transactionId   the identifier of the verification, or {@code null}
     * @param otherProperties the other keys of the content
     * @throws NullPointerException if {@code fromDevice} or {@code methods} is {@code null}
     */
    public VerificationReady {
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
