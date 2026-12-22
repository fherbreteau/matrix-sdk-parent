package io.github.fherbreteau.matrix_client.model.events.verification;

import java.util.Map;

import io.github.fherbreteau.matrix_client.model.ModelValues;
import io.github.fherbreteau.matrix_client.model.events.EventContent;
import io.github.fherbreteau.matrix_client.model.events.EventRegistrar;
import io.github.fherbreteau.matrix_client.model.events.relation.RelatesTo;

/**
 * Content of an {@code m.key.verification.done} event, which tells the other device that the verification completed
 * successfully. It is sent as a to-device event or in the room of the request.
 *
 * @param mRelatesTo      the {@link RelatesTo#REFERENCE} relationship to the in-room request event
 *                            ({@code m.relates_to}); required when sent in a room, {@code null} if absent
 * @param transactionId   the identifier of the verification or request; required when sent as a to-device message,
 *                            {@code null} if absent
 * @param otherProperties the other keys of the content; never {@code null} once decoded, possibly empty
 * @spec https://spec.matrix.org/v1.19/client-server-api/#mkeyverificationdone m.key.verification.done
 * @spec https://spec.matrix.org/v1.19/client-server-api/#key-verification-framework Key verification framework
 */
public record VerificationDone(RelatesTo mRelatesTo, String transactionId, Map<String, Object> otherProperties)
        implements EventContent {
    /** Creates a VerificationDone value. */
    public VerificationDone {
        otherProperties = otherProperties == null ? Map.of() : ModelValues.immutableValue(otherProperties);
    }

    /** The event type of this content: {@value}. */
    public static final String TYPE = "m.key.verification.done";

    static {
        EventRegistrar.getInstance().registerEvent(TYPE, VerificationDone.class);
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
