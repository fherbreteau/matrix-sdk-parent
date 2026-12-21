package io.github.fherbreteau.matrix_client.model.events.call;

import static java.util.Objects.requireNonNull;

import java.util.Map;

import io.github.fherbreteau.matrix_client.model.ModelValues;
import io.github.fherbreteau.matrix_client.model.events.EventContent;
import io.github.fherbreteau.matrix_client.model.events.EventRegistrar;

/**
 * Content of an {@code m.call.select_answer} event, sent by the caller once it has chosen which of the answers (or
 * rejections) to the invite it accepts. A callee that sees another party selected ends the call and tells the user that
 * the call was answered elsewhere. Clients that implement calls of version {@code 0} ignore this event.
 *
 * @param callId          the ID of the call, an opaque identifier; never {@code null}
 * @param partyId         the ID of the party of the caller; never {@code null}
 * @param selectedPartyId the {@code party_id} of the answer the caller chose; never {@code null}
 * @param version         the version of the VoIP specification the event follows; never {@code null}
 * @param otherProperties the other keys of the content; never {@code null} once decoded, possibly empty
 * @spec https://spec.matrix.org/v1.19/client-server-api/#mcallselect_answer m.call.select_answer
 */
public record CallSelectAnswer(String callId, String partyId, String selectedPartyId, CallVersion version,
        Map<String, Object> otherProperties) implements EventContent, CallEventFields {

    /** The event type of this content: {@value}. */
    public static final String TYPE = "m.call.select_answer";

    static {
        EventRegistrar.getInstance().registerEvent(TYPE, CallSelectAnswer.class);
    }

    /**
     * Creates a call answer selection content.
     *
     * @param callId          the ID of the call
     * @param partyId         the ID of the party of the caller
     * @param selectedPartyId the {@code party_id} of the chosen answer
     * @param version         the version of the VoIP specification the event follows
     * @param otherProperties the other keys of the content
     * @throws NullPointerException if {@code callId}, {@code partyId}, {@code selectedPartyId} or {@code version} is
     *                                  {@code null}
     */
    public CallSelectAnswer {
        requireNonNull(callId);
        requireNonNull(partyId);
        requireNonNull(selectedPartyId);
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
