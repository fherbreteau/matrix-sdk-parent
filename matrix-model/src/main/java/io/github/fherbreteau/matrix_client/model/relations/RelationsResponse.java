package io.github.fherbreteau.matrix_client.model.relations;

import io.github.fherbreteau.matrix_client.model.ModelValues;
import static java.util.Objects.requireNonNull;

import java.util.List;

import io.github.fherbreteau.matrix_client.model.events.ClientEvent;

/**
 * One page of the events that relate to a given parent event, optionally restricted to a relationship type and an event
 * type.
 *
 * @param chunk          the child events of the parent event, most recent first in topological order; never
 *                           {@code null}
 * @param nextBatch      the token to fetch the next page; {@code null} on the last page
 * @param prevBatch      the token to fetch the previous page; {@code null} on the first page
 * @param recursionDepth the depth to which the server recursed; present if and only if the request set {@code recurse},
 *                           {@code null} otherwise
 * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv1roomsroomidrelationseventid GET
 *       /_matrix/client/v1/rooms/{roomId}/relations/{eventId}
 * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv1roomsroomidrelationseventidreltype GET
 *       /_matrix/client/v1/rooms/{roomId}/relations/{eventId}/{relType}
 * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv1roomsroomidrelationseventidreltypeeventtype
 *       GET /_matrix/client/v1/rooms/{roomId}/relations/{eventId}/{relType}/{eventType}
 */
public record RelationsResponse(List<ClientEvent> chunk, String nextBatch, String prevBatch, Integer recursionDepth) {

    /**
     * Creates a page of related events.
     *
     * @param chunk          the child events of the parent event
     * @param nextBatch      the token to fetch the next page
     * @param prevBatch      the token to fetch the previous page
     * @param recursionDepth the depth to which the server recursed
     * @throws NullPointerException if {@code chunk} is {@code null}
     */
    public RelationsResponse {
        chunk = ModelValues.immutableValue(chunk);

        requireNonNull(chunk);
    }
}
