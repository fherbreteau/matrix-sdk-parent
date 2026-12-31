package io.github.fherbreteau.matrix_client.core.async;

import io.github.fherbreteau.matrix_client.core.MessageSearchManagement;
import io.github.fherbreteau.matrix_client.core.exception.MatrixException;
import io.github.fherbreteau.matrix_client.model.EventId;
import io.github.fherbreteau.matrix_client.model.RoomId;
import io.github.fherbreteau.matrix_client.model.relations.RelationsResponse;
import io.github.fherbreteau.matrix_client.model.relations.ThreadsResponse;
import io.github.fherbreteau.matrix_client.model.search.SearchRequest;
import io.github.fherbreteau.matrix_client.model.search.SearchResponse;
import java.util.concurrent.CompletableFuture;

/**
 * Asynchronous view of {@link MessageSearchManagement}. Every operation returns without waiting for the network and
 * gives the result of the blocking form. The exceptions documented as thrown complete the returned future instead, and
 * cancelling a future cancels the request in flight.
 */
public interface AsyncMessageSearchManagement {

    /**
     * Searches room events using the supplied search criteria and optional pagination token.
     *
     * @param request   search criteria and filters
     * @param nextBatch pagination token from a prior response, or {@code null} to begin a search
     * @return a future completed with matching results and pagination information
     * @throws NullPointerException if {@code request} is {@code null}
     * @throws MatrixException      if the homeserver rejects the authenticated request, including for rate limiting
     * @spec https://spec.matrix.org/v1.19/client-server-api/#post_matrixclientv3search POST /_matrix/client/v3/search
     */
    CompletableFuture<SearchResponse> search(SearchRequest request, String nextBatch);

    /**
     * Retrieves child events related to a parent event, optionally filtered by relation and event type.
     *
     * @param roomId    room containing the parent event
     * @param eventId   parent event identifier
     * @param relType   relation type filter, or {@code null} to include all relation types
     * @param eventType child event type filter, or {@code null} to include all event types; requires {@code relType}
     * @param from      pagination start token, or {@code null} to start at the most recent event
     * @param to        pagination end token, or {@code null} to continue to the result limit
     * @param limit     maximum number of results, or {@code null} to let the homeserver choose
     * @return a future completed with matching child events and pagination information
     * @throws NullPointerException     if {@code roomId} or {@code eventId} is {@code null}
     * @throws IllegalArgumentException if {@code eventType} is provided while {@code relType} is {@code null}
     * @throws MatrixException          if the event is unavailable to the user or the homeserver rejects the request;
     *                                      these relation endpoints do not define rate limiting
     * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv1roomsroomidrelationseventid GET
     *       /_matrix/client/v1/rooms/{roomId}/relations/{eventId}
     * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv1roomsroomidrelationseventidreltype GET
     *       /_matrix/client/v1/rooms/{roomId}/relations/{eventId}/{relType}
     * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv1roomsroomidrelationseventidreltypeeventtype
     *       GET /_matrix/client/v1/rooms/{roomId}/relations/{eventId}/{relType}/{eventType}
     */
    CompletableFuture<RelationsResponse> getRelations(RoomId roomId, EventId eventId, String relType, String eventType,
            String from, String to, Integer limit);

    /**
     * Retrieves a page of thread-root events in a room.
     *
     * @param roomId room whose threads to retrieve
     * @param from   pagination token, or {@code null} to start from the most recent thread
     * @param limit  maximum number of results, or {@code null} to let the homeserver choose
     * @return a future completed with thread-root events and pagination information
     * @throws NullPointerException if {@code roomId} is {@code null}
     * @throws MatrixException      if the homeserver rejects the authenticated request, including for rate limiting
     * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv1roomsroomidthreads GET
     *       /_matrix/client/v1/rooms/{roomId}/threads
     */
    CompletableFuture<ThreadsResponse> getThreads(RoomId roomId, String from, Integer limit);
}
