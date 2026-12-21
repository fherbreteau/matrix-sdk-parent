package io.github.fherbreteau.matrix_client.model.events.account;

import io.github.fherbreteau.matrix_client.model.ModelValues;
import java.net.URI;
import java.util.List;
import java.util.Map;

import io.github.fherbreteau.matrix_client.model.events.EventContent;
import io.github.fherbreteau.matrix_client.model.events.EventRegistrar;

/**
 * Content of an {@code m.accepted_terms} global account data event, which lists the URLs of the terms of service the
 * user has already accepted, so that clients do not present them again. It is defined by the Identity Service API but
 * stored in the account data of the homeserver.
 *
 * @param accepted        the URLs of the terms the user has accepted, appended to when the user accepts new terms;
 *                            {@code null} if absent
 * @param otherProperties the other keys of the content; never {@code null} once decoded, possibly empty
 * @spec https://spec.matrix.org/v1.19/identity-service-api/#maccepted_terms m.accepted_terms
 * @spec https://spec.matrix.org/v1.19/identity-service-api/#terms-of-service Terms of service
 */
public record AcceptedTerms(List<URI> accepted, Map<String, Object> otherProperties) implements EventContent {
    /** Creates a AcceptedTerms value. */
    public AcceptedTerms {
        accepted = ModelValues.immutableValue(accepted);
        otherProperties = otherProperties == null ? Map.of() : ModelValues.immutableValue(otherProperties);
    }

    /** The event type of this content: {@value}. */
    public static final String TYPE = "m.accepted_terms";

    static {
        EventRegistrar.getInstance().registerEvent(TYPE, AcceptedTerms.class);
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
