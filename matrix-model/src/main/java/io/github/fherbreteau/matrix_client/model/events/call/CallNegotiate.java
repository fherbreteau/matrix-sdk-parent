package io.github.fherbreteau.matrix_client.model.events.call;

import static java.util.Objects.requireNonNull;

import java.time.Duration;
import java.util.Map;

import io.github.fherbreteau.matrix_client.model.ModelValues;
import io.github.fherbreteau.matrix_client.model.events.EventContent;
import io.github.fherbreteau.matrix_client.model.events.EventRegistrar;

/**
 * Content of an {@code m.call.negotiate} event, which offers new SDP to the other party during a call: media pause,
 * hold and resume, ICE restarts, upgrade or downgrade between voice and video. It can only be sent when both the invite
 * and the accepted answer have version {@code "1"}. The receiver answers with another {@code m.call.negotiate} event
 * whose description has the type {@code answer}.
 *
 * @param callId            the ID of the call, an opaque identifier; never {@code null}
 * @param description       the new session description, an offer or an answer; never {@code null}
 * @param lifetime          the time the negotiation is valid for (milliseconds in JSON): once its age exceeds it, the
 *                              sender considers the negotiation failed and the receiver ignores it; never {@code null}
 * @param partyId           the ID of the party that sent the event; never {@code null}
 * @param sdpStreamMetadata the metadata of the streams that will be sent, keyed by stream ID; {@code null} if absent
 * @param version           the version of the VoIP specification the event follows; never {@code null}
 * @param otherProperties   the other keys of the content; never {@code null} once decoded, possibly empty
 * @spec https://spec.matrix.org/v1.19/client-server-api/#mcallnegotiate m.call.negotiate
 */
public record CallNegotiate(String callId, SessionDescription description, Duration lifetime, String partyId,
        Map<String, StreamMetadata> sdpStreamMetadata, CallVersion version, Map<String, Object> otherProperties)
        implements EventContent, CallEventFields {

    /** The event type of this content: {@value}. */
    public static final String TYPE = "m.call.negotiate";

    static {
        EventRegistrar.getInstance().registerEvent(TYPE, CallNegotiate.class);
    }

    /**
     * Creates a call negotiation content.
     *
     * @param callId            the ID of the call
     * @param description       the new session description
     * @param lifetime          the time the negotiation is valid for
     * @param partyId           the ID of the party that sent the event
     * @param sdpStreamMetadata the metadata of the streams that will be sent
     * @param version           the version of the VoIP specification the event follows
     * @param otherProperties   the other keys of the content
     * @throws NullPointerException if {@code callId}, {@code description}, {@code lifetime}, {@code partyId} or
     *                                  {@code version} is {@code null}
     */
    public CallNegotiate {
        requireNonNull(callId);
        requireNonNull(description);
        requireNonNull(lifetime);
        requireNonNull(partyId);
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
