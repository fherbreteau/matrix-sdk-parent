package io.github.fherbreteau.matrix_client.model.events.call;

import static java.util.Objects.requireNonNull;

import java.util.Map;

import io.github.fherbreteau.matrix_client.model.ModelValues;
import io.github.fherbreteau.matrix_client.model.events.EventContent;
import io.github.fherbreteau.matrix_client.model.events.EventRegistrar;

/**
 * Content of an {@code m.call.reject} event, sent by the callee to reject a call whose invite has version {@code "1"},
 * on all its devices. The caller selects it with {@code m.call.select_answer}, like an answer. For an invite of version
 * {@code 0}, the callee sends an {@code m.call.hangup} instead. The rejection has no reason: it always means that the
 * user chose not to answer.
 *
 * @param callId          the ID of the call, an opaque identifier; never {@code null}
 * @param partyId         the ID of the party that sent the event; never {@code null}
 * @param version         the version of the VoIP specification the event follows; never {@code null}
 * @param otherProperties the other keys of the content; never {@code null} once decoded, possibly empty
 * @spec https://spec.matrix.org/v1.19/client-server-api/#mcallreject m.call.reject
 */
public record CallReject(String callId, String partyId, CallVersion version, Map<String, Object> otherProperties)
        implements EventContent, CallEventFields {

    /** The event type of this content: {@value}. */
    public static final String TYPE = "m.call.reject";

    static {
        EventRegistrar.getInstance().registerEvent(TYPE, CallReject.class);
    }

    /**
     * Creates a call rejection content.
     *
     * @param callId          the ID of the call
     * @param partyId         the ID of the party that sent the event
     * @param version         the version of the VoIP specification the event follows
     * @param otherProperties the other keys of the content
     * @throws NullPointerException if {@code callId}, {@code partyId} or {@code version} is {@code null}
     */
    public CallReject {
        requireNonNull(callId);
        requireNonNull(partyId);
        requireNonNull(version);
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
