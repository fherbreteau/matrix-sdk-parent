package io.github.fherbreteau.matrix_client.model.events.call;

import io.github.fherbreteau.matrix_client.model.ModelValues;
import java.util.Map;

import io.github.fherbreteau.matrix_client.model.events.EventContent;
import io.github.fherbreteau.matrix_client.model.events.EventRegistrar;

/**
 * Content of an {@code m.call.sdp_stream_metadata_changed} event, sent during a call when the metadata of a stream
 * changes, for example when a track is muted, but no negotiation is required.
 * <p>
 * The event was added after v1.10: its required fields are not checked, so that a partial content still decodes.
 *
 * @param callId            the ID of the call, an opaque identifier; required by the specification, {@code null} if
 *                              absent
 * @param partyId           the ID of the party that sent the event; required by the specification, {@code null} if
 *                              absent
 * @param sdpStreamMetadata the new metadata of the streams, keyed by stream ID; required by the specification,
 *                              {@code null} if absent. Added in Matrix v1.11.
 * @param version           the version of the VoIP specification the event follows; required by the specification,
 *                              {@code null} if absent
 * @param otherProperties   the other keys of the content; never {@code null} once decoded, possibly empty
 * @spec https://spec.matrix.org/v1.19/client-server-api/#mcallsdp_stream_metadata_changed
 *       m.call.sdp_stream_metadata_changed
 * @spec https://spec.matrix.org/v1.19/client-server-api/#streams Streams
 * @matrix.added v1.11
 */
public record CallSdpStreamMetadataChanged(String callId, String partyId, Map<String, StreamMetadata> sdpStreamMetadata,
        CallVersion version, Map<String, Object> otherProperties) implements EventContent, CallEventFields {
    /** Creates a CallSdpStreamMetadataChanged value. */
    public CallSdpStreamMetadataChanged {
        sdpStreamMetadata = ModelValues.immutableValue(sdpStreamMetadata);
        otherProperties = otherProperties == null ? Map.of() : ModelValues.immutableValue(otherProperties);
    }

    /** The event type of this content: {@value}. */
    public static final String TYPE = "m.call.sdp_stream_metadata_changed";

    static {
        EventRegistrar.getInstance().registerEvent(TYPE, CallSdpStreamMetadataChanged.class);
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
