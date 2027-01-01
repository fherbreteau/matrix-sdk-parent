package io.github.fherbreteau.matrix_client.core.async;

import io.github.fherbreteau.matrix_client.core.SpaceManagement;
import io.github.fherbreteau.matrix_client.core.exception.MatrixException;
import io.github.fherbreteau.matrix_client.model.RoomId;
import io.github.fherbreteau.matrix_client.model.space.SpaceHierarchyResponse;
import java.util.concurrent.CompletableFuture;

/**
 * Asynchronous view of {@link SpaceManagement}. Every operation returns without waiting for the network and gives the
 * result of the blocking form. The exceptions documented as thrown complete the returned future instead, and cancelling
 * a future cancels the request in flight.
 */
public interface AsyncSpaceManagement {

    /**
     * Retrieves a paginated view of a room or space hierarchy.
     *
     * @param roomId        room or space whose hierarchy is requested
     * @param from          pagination token, or {@code null} to start at the root
     * @param limit         maximum number of children to return, or {@code null} to let the homeserver choose
     * @param maxDepth      maximum hierarchy depth to traverse, or {@code null} to use the homeserver default
     * @param suggestedOnly whether to return only suggested children, or {@code null} to omit the option
     * @return a future completed with hierarchy nodes and pagination information
     * @throws NullPointerException if {@code roomId} is {@code null}
     * @throws MatrixException      if the room is unavailable or the homeserver rejects the authenticated request,
     *                                  including for rate limiting
     * @matrix.changed v1.15 The returned room summaries include allowed room IDs, encryption algorithms, and room
     *                 versions.
     * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv1roomsroomidhierarchy GET
     *       /_matrix/client/v1/rooms/{roomId}/hierarchy
     */
    CompletableFuture<SpaceHierarchyResponse> getHierarchy(RoomId roomId, String from, Integer limit, Integer maxDepth,
            Boolean suggestedOnly);
}
