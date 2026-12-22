package io.github.fherbreteau.matrix_client.model.relations;

import io.github.fherbreteau.matrix_client.model.ModelValues;
import static java.util.Objects.requireNonNull;

import java.util.List;

import io.github.fherbreteau.matrix_client.model.events.ClientEvent;

/**
 * One page of the thread roots of a room.
 *
 * @param chunk     the thread roots, ordered by the latest event of each thread, with their bundled thread aggregation;
 *                      never {@code null}
 * @param nextBatch the token to pass as {@code from} to fetch the next page; {@code null} on the last page
 * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv1roomsroomidthreads GET
 *       /_matrix/client/v1/rooms/{roomId}/threads
 */
public record ThreadsResponse(List<ClientEvent> chunk, String nextBatch) {

    /**
     * Creates a page of thread roots.
     *
     * @param chunk     the thread roots
     * @param nextBatch the token to fetch the next page
     * @throws NullPointerException if {@code chunk} is {@code null}
     */
    public ThreadsResponse {
        chunk = ModelValues.immutableValue(chunk);

        requireNonNull(chunk);
    }
}
