package io.github.fherbreteau.matrix_client.model.events.call;

import static java.util.Objects.requireNonNull;

import java.util.Map;

import io.github.fherbreteau.matrix_client.model.ModelValues;
import io.github.fherbreteau.matrix_client.model.events.EventContent;
import io.github.fherbreteau.matrix_client.model.events.EventRegistrar;

/**
 * Content of an {@code m.call.answer} event, sent by the callee to answer a call.
 * <p>
 * The {@code party_id} field is required by the specification, but not checked: the events of calls of version
 * {@code 0}, which clients must still accept, were defined before it was added.
 *
 * @param answer            the session description of the answer; never {@code null}
 * @param callId            the ID of the call, an opaque identifier; never {@code null}
 * @param partyId           the ID of the party that sent the event, which the caller selects with
 *                              {@code m.call.select_answer}; {@code null} if absent, as in the calls of version
 *                              {@code 0}
 * @param sdpStreamMetadata the metadata of the streams that will be sent, keyed by stream ID; {@code null} if absent,
 *                              in which case the callee does not support it and only one stream can be used
 * @param version           the version of the VoIP specification the event follows; never {@code null}
 * @param otherProperties   the other keys of the content; never {@code null} once decoded, possibly empty
 * @spec https://spec.matrix.org/v1.19/client-server-api/#mcallanswer m.call.answer
 */
public record CallAnswer(SessionDescription answer, String callId, String partyId,
        Map<String, StreamMetadata> sdpStreamMetadata, CallVersion version, Map<String, Object> otherProperties)
        implements EventContent, CallEventFields {

    /** The event type of this content: {@value}. */
    public static final String TYPE = "m.call.answer";

    static {
        EventRegistrar.getInstance().registerEvent(TYPE, CallAnswer.class);
    }

    /**
     * Creates a call answer content.
     *
     * @param answer            the session description of the answer
     * @param callId            the ID of the call
     * @param partyId           the ID of the party that sent the event
     * @param sdpStreamMetadata the metadata of the streams that will be sent
     * @param version           the version of the VoIP specification the event follows
     * @param otherProperties   the other keys of the content
     * @throws NullPointerException if {@code answer}, {@code callId} or {@code version} is {@code null}
     */
    public CallAnswer {
        requireNonNull(answer);
        requireNonNull(callId);
        requireNonNull(version);
        sdpStreamMetadata = ModelValues.immutableValue(sdpStreamMetadata);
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
