package io.github.fherbreteau.matrix_client.model.events.relation;

import static java.util.Objects.requireNonNull;

import io.github.fherbreteau.matrix_client.model.EventId;

/**
 * Event that a message replies to, the {@code m.in_reply_to} object of {@code m.relates_to}.
 *
 * @param eventId the ID of the event replied to; never {@code null}
 * @spec https://spec.matrix.org/v1.19/client-server-api/#rich-replies Rich replies
 */
public record InReplyTo(EventId eventId) {

    /**
     * Creates a reply target.
     *
     * @param eventId the ID of the event replied to
     * @throws NullPointerException if {@code eventId} is {@code null}
     */
    public InReplyTo {
        requireNonNull(eventId);
    }
}
