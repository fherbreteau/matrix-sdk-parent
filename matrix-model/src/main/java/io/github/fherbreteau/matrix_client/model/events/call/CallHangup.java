package io.github.fherbreteau.matrix_client.model.events.call;

import static java.util.Objects.requireNonNull;

import java.util.Map;

import io.github.fherbreteau.matrix_client.model.ModelValues;
import io.github.fherbreteau.matrix_client.model.ProtocolEnumValue;
import io.github.fherbreteau.matrix_client.model.events.EventContent;
import io.github.fherbreteau.matrix_client.model.events.EventRegistrar;

/**
 * Content of an {@code m.call.hangup} event, sent by either party to end a call, once it is established or before, to
 * abort it. The callee of a call whose invite has version {@code 0} also sends it to reject the call.
 * <p>
 * The {@code party_id} and {@code reason} fields are required by the specification, but not checked: the events of
 * calls of version {@code 0}, which clients must still accept, were defined before {@code party_id} was added and when
 * {@code reason} was optional.
 *
 * @param callId          the ID of the call, an opaque identifier; never {@code null}
 * @param partyId         the ID of the party that sent the event; {@code null} if absent, as in the calls of version
 *                            {@code 0}
 * @param reason          the reason of the hangup; {@code null} if absent, to be treated as {@link Reason#USER_HANGUP}
 * @param version         the version of the VoIP specification the event follows; never {@code null}
 * @param otherProperties the other keys of the content; never {@code null} once decoded, possibly empty
 * @spec https://spec.matrix.org/v1.19/client-server-api/#mcallhangup m.call.hangup
 */
public record CallHangup(String callId, String partyId, Reason reason, CallVersion version,
        Map<String, Object> otherProperties) implements EventContent, CallEventFields {

    /** The event type of this content: {@value}. */
    public static final String TYPE = "m.call.hangup";

    static {
        EventRegistrar.getInstance().registerEvent(TYPE, CallHangup.class);
    }

    /**
     * Creates a call hangup content.
     *
     * @param callId          the ID of the call
     * @param partyId         the ID of the party that sent the event
     * @param reason          the reason of the hangup
     * @param version         the version of the VoIP specification the event follows
     * @param otherProperties the other keys of the content
     * @throws NullPointerException if {@code callId} or {@code version} is {@code null}
     */
    public CallHangup {
        requireNonNull(callId);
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
     * Reason of a call hangup.
     *
     * @spec https://spec.matrix.org/v1.19/client-server-api/#mcallhangup m.call.hangup
     */
    public enum Reason implements ProtocolEnumValue {
        /**
         * The connection failed after some media was exchanged ({@code ice_timeout}). After an ICE renegotiation,
         * clients send it rather than {@link #ICE_FAILED} if media was previously received, even if the renegotiation
         * itself failed.
         */
        ICE_TIMEOUT("ice_timeout"),
        /** ICE negotiation failed and no media connection could be established ({@code ice_failed}). */
        ICE_FAILED("ice_failed"),
        /** The other party did not answer in time ({@code invite_timeout}). */
        INVITE_TIMEOUT("invite_timeout"),
        /**
         * The user chose to end the call ({@code user_hangup}). An absent reason is treated as this one, for backward
         * compatibility with calls of version {@code 0}.
         */
        USER_HANGUP("user_hangup"),
        /**
         * The client could not start capturing media in a way that lets it continue the call
         * ({@code user_media_failed}).
         */
        USER_MEDIA_FAILED("user_media_failed"),
        /**
         * The user is busy ({@code user_busy}), mainly for bridging to other networks such as the PSTN: a Matrix client
         * already in a call does not generally reject a new one unless the user chose to.
         */
        USER_BUSY("user_busy"),
        /**
         * Some other failure prevented the client from continuing the call, rather than the user choosing to end it
         * ({@code unknown_error}).
         */
        UNKNOWN_ERROR("unknown_error");

        private final String wireValue;

        Reason(String wireValue) {
            this.wireValue = wireValue;
        }

        /**
         * Returns the exact protocol token.
         *
         * @return the protocol token
         */
        @Override
        public String wireValue() {
            return wireValue;
        }

    }
}
