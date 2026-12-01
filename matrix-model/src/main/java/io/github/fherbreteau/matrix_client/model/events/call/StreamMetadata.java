package io.github.fherbreteau.matrix_client.model.events.call;

import static java.util.Objects.requireNonNull;

/**
 * Metadata describing one stream of a call, the value of an entry of the {@code sdp_stream_metadata} map (keyed by
 * stream ID) of the {@code m.call.invite}, {@code m.call.answer}, {@code m.call.negotiate} and
 * {@code m.call.sdp_stream_metadata_changed} events.
 * <p>
 * Clients ignore an incoming stream absent from a present {@code sdp_stream_metadata}, and a stream whose purpose they
 * do not know: the purpose is therefore kept as a string.
 *
 * @param audioMuted whether the audio track of the stream is muted; {@code null} for the specification default,
 *                       {@code false}. Added in Matrix v1.11.
 * @param purpose    the purpose of the stream, for example {@link #USER_MEDIA} or {@link #SCREEN_SHARE}; never
 *                       {@code null}
 * @param videoMuted whether the video track of the stream is muted; {@code null} for the specification default,
 *                       {@code false}. Added in Matrix v1.11.
 * @matrix.changed v1.11 Adds audio and video mute status.
 * @spec https://spec.matrix.org/v1.19/client-server-api/#streams Streams
 */
public record StreamMetadata(Boolean audioMuted, String purpose, Boolean videoMuted) {

    /** Purpose of a stream that contains the webcam and/or microphone tracks: {@value}. */
    public static final String USER_MEDIA = "m.usermedia";

    /** Purpose of a stream that contains the screen-sharing tracks: {@value}. */
    public static final String SCREEN_SHARE = "m.screenshare";

    /**
     * Creates stream metadata.
     *
     * @param audioMuted whether the audio track of the stream is muted
     * @param purpose    the purpose of the stream
     * @param videoMuted whether the video track of the stream is muted
     * @throws NullPointerException if {@code purpose} is {@code null}
     */
    public StreamMetadata {
        requireNonNull(purpose);
    }
}
