package io.github.fherbreteau.matrix_client.model.events.call;

import static java.util.Objects.requireNonNull;

import java.util.List;
import java.util.Map;

import io.github.fherbreteau.matrix_client.model.ModelValues;
import io.github.fherbreteau.matrix_client.model.events.EventContent;
import io.github.fherbreteau.matrix_client.model.events.EventRegistrar;

/**
 * Content of an {@code m.call.candidates} event, sent by the caller after the invite and by the callee after the
 * answer, to give the other party additional ICE candidates to try.
 * <p>
 * The {@code party_id} field is required by the specification, but not checked: the events of calls of version
 * {@code 0}, which clients must still accept, were defined before it was added.
 *
 * @param callId          the ID of the call, an opaque identifier; never {@code null}
 * @param candidates      the ICE candidates; never {@code null}
 * @param partyId         the ID of the party that sent the event; {@code null} if absent, as in the calls of version
 *                            {@code 0}
 * @param version         the version of the VoIP specification the event follows; never {@code null}
 * @param otherProperties the other keys of the content; never {@code null} once decoded, possibly empty
 * @spec https://spec.matrix.org/v1.19/client-server-api/#mcallcandidates m.call.candidates
 * @spec https://spec.matrix.org/v1.19/client-server-api/#end-of-candidates End-of-candidates
 */
public record CallCandidates(String callId, List<Candidate> candidates, String partyId, CallVersion version,
        Map<String, Object> otherProperties) implements EventContent, CallEventFields {

    /** The event type of this content: {@value}. */
    public static final String TYPE = "m.call.candidates";

    static {
        EventRegistrar.getInstance().registerEvent(TYPE, CallCandidates.class);
    }

    /**
     * Creates a call candidates content.
     *
     * @param callId          the ID of the call
     * @param candidates      the ICE candidates
     * @param partyId         the ID of the party that sent the event
     * @param version         the version of the VoIP specification the event follows
     * @param otherProperties the other keys of the content
     * @throws NullPointerException if {@code callId}, {@code candidates} or {@code version} is {@code null}
     */
    public CallCandidates {
        requireNonNull(callId);
        candidates = ModelValues.immutableValue(requireNonNull(candidates));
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

    /**
     * ICE candidate. At least one of {@code sdpMid} and {@code sdpMLineIndex} is required, except for the
     * end-of-candidates candidate, whose {@code candidate} is the empty string; this is not checked.
     * <p>
     * The JSON names of these fields are already in camelCase, as in the WebRTC API.
     *
     * @param candidate     the SDP {@code a} line of the candidate, or the empty string for the end-of-candidates
     *                          candidate, which tells that no more candidates will be sent; never {@code null}
     * @param sdpMLineIndex the index of the SDP {@code m} line this candidate is intended for; {@code null} if absent
     * @param sdpMid        the SDP media type this candidate is intended for; {@code null} if absent
     * @spec https://spec.matrix.org/v1.19/client-server-api/#mcallcandidates m.call.candidates
     */
    public record Candidate(String candidate, Integer sdpMLineIndex, String sdpMid) {

        /**
         * Creates an ICE candidate.
         *
         * @param candidate     the SDP {@code a} line of the candidate, or the empty string
         * @param sdpMLineIndex the index of the SDP {@code m} line this candidate is intended for
         * @param sdpMid        the SDP media type this candidate is intended for
         * @throws NullPointerException if {@code candidate} is {@code null}
         */
        public Candidate {
            requireNonNull(candidate);
        }
    }
}
