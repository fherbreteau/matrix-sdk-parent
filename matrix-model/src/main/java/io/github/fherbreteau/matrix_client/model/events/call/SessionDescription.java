package io.github.fherbreteau.matrix_client.model.events.call;

import static java.util.Objects.requireNonNull;

/**
 * Session description of a call, a WebRTC {@code RTCSessionDescriptionInit} object: the {@code offer} of an
 * {@code m.call.invite}, the {@code answer} of an {@code m.call.answer} and the {@code description} of an
 * {@code m.call.negotiate} event.
 * <p>
 * The {@code type} field is redundant in these events but mandatory, for ease of use with the WebRTC API. Receiving
 * clients should not validate it, but simply pass the object to the WebRTC API: it is therefore kept as a string.
 *
 * @param sdp  the SDP text of the session description; never {@code null}
 * @param type the type of the session description: {@link #OFFER} in an {@code m.call.invite}, {@link #ANSWER} in an
 *                 {@code m.call.answer}, one of them in an {@code m.call.negotiate}; never {@code null}
 * @spec https://spec.matrix.org/v1.19/client-server-api/#mcallinvite m.call.invite
 * @spec https://spec.matrix.org/v1.19/client-server-api/#mcallanswer m.call.answer
 * @spec https://spec.matrix.org/v1.19/client-server-api/#mcallnegotiate m.call.negotiate
 */
public record SessionDescription(String sdp, String type) {

    /** Type of a session description that offers a session: {@value}. */
    public static final String OFFER = "offer";

    /** Type of a session description that answers an offer: {@value}. */
    public static final String ANSWER = "answer";

    /**
     * Creates a session description.
     *
     * @param sdp  the SDP text of the session description
     * @param type the type of the session description
     * @throws NullPointerException if {@code sdp} or {@code type} is {@code null}
     */
    public SessionDescription {
        requireNonNull(sdp);
        requireNonNull(type);
    }
}
