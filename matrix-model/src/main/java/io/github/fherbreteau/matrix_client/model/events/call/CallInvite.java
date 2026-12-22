package io.github.fherbreteau.matrix_client.model.events.call;

import static java.util.Objects.requireNonNull;

import java.time.Duration;
import java.util.Map;

import io.github.fherbreteau.matrix_client.model.ModelValues;
import io.github.fherbreteau.matrix_client.model.UserId;
import io.github.fherbreteau.matrix_client.model.events.EventContent;
import io.github.fherbreteau.matrix_client.model.events.EventRegistrar;

/**
 * Content of an {@code m.call.invite} event, sent by the caller to establish a call.
 * <p>
 * The {@code party_id} field is required by the specification, but not checked: the events of calls of version
 * {@code 0}, which clients must still accept, were defined before it was added.
 *
 * @param callId            the ID of the call, an opaque identifier; never {@code null}
 * @param invitee           the user being called; {@code null} if any member of the room other than the sender can
 *                              answer
 * @param lifetime          the time the invite is valid for (milliseconds in JSON): once the age of the invite exceeds
 *                              it, clients discard it and no longer show the call as awaiting an answer; never
 *                              {@code null}
 * @param offer             the session description offered by the caller; never {@code null}
 * @param partyId           the ID of the party that sent the event; {@code null} if absent, as in the calls of version
 *                              {@code 0}
 * @param sdpStreamMetadata the metadata of the streams that will be sent, keyed by stream ID; {@code null} if absent,
 *                              in which case the caller does not support it and only one stream can be used
 * @param version           the version of the VoIP specification the event follows; never {@code null}
 * @param otherProperties   the other keys of the content; never {@code null} once decoded, possibly empty
 * @spec https://spec.matrix.org/v1.19/client-server-api/#mcallinvite m.call.invite
 * @spec https://spec.matrix.org/v1.19/client-server-api/#voice-over-ip Voice over IP
 */
public record CallInvite(String callId, UserId invitee, Duration lifetime, SessionDescription offer, String partyId,
        Map<String, StreamMetadata> sdpStreamMetadata, CallVersion version, Map<String, Object> otherProperties)
        implements EventContent, CallEventFields {

    /** The event type of this content: {@value}. */
    public static final String TYPE = "m.call.invite";

    static {
        EventRegistrar.getInstance().registerEvent(TYPE, CallInvite.class);
    }

    /**
     * Creates a call invite content.
     *
     * @param callId            the ID of the call
     * @param invitee           the user being called
     * @param lifetime          the time the invite is valid for
     * @param offer             the session description offered by the caller
     * @param partyId           the ID of the party that sent the event
     * @param sdpStreamMetadata the metadata of the streams that will be sent
     * @param version           the version of the VoIP specification the event follows
     * @param otherProperties   the other keys of the content
     * @throws NullPointerException if {@code callId}, {@code lifetime}, {@code offer} or {@code version} is
     *                                  {@code null}
     */
    public CallInvite {
        requireNonNull(callId);
        requireNonNull(lifetime);
        requireNonNull(offer);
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
