package io.github.fherbreteau.matrix_client.core.async;

import io.github.fherbreteau.matrix_client.core.UserDirectoryManagement;
import io.github.fherbreteau.matrix_client.core.exception.MatrixException;
import io.github.fherbreteau.matrix_client.model.UserId;
import io.github.fherbreteau.matrix_client.model.room.MutualRoomsResponse;
import io.github.fherbreteau.matrix_client.model.userdirectory.UserDirectorySearchRequest;
import io.github.fherbreteau.matrix_client.model.userdirectory.UserDirectorySearchResponse;
import java.util.concurrent.CompletableFuture;

/**
 * Asynchronous view of {@link UserDirectoryManagement}. Every operation returns without waiting for the network and
 * gives the result of the blocking form. The exceptions documented as thrown complete the returned future instead, and
 * cancelling a future cancels the request in flight.
 */
public interface AsyncUserDirectoryManagement {

    /**
     * Searches the homeserver's user directory using the supplied criteria.
     *
     * @param request search criteria and result limit
     * @return a future completed with matching users and any limited-result indication
     * @throws MatrixException      if the request fails or its response cannot be decoded
     * @throws NullPointerException if {@code request} is {@code null}
     * @spec https://spec.matrix.org/v1.19/client-server-api/#post_matrixclientv3user_directorysearch POST
     *       /_matrix/client/v3/user_directory/search
     */
    CompletableFuture<UserDirectorySearchResponse> search(UserDirectorySearchRequest request);

    /**
     * Retrieves rooms shared by the authenticated user and another user.
     *
     * @param userId user whose shared rooms to list
     * @param from   pagination token, or {@code null} to start from the first page
     * @param limit  maximum number of rooms, or {@code null} to leave it unspecified
     * @return a future completed with shared rooms and pagination information
     * @throws MatrixException               if the request fails or its response cannot be decoded
     * @throws NullPointerException          if {@code userId} is {@code null}
     * @throws UnsupportedOperationException if the client belongs to an application service, because the endpoint names
     *                                           the other user with the parameter of identity assertion; no request is
     *                                           sent
     * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv1mutual_rooms GET
     *       /_matrix/client/v1/mutual_rooms
     * @matrix.added v1.19
     */
    CompletableFuture<MutualRoomsResponse> getMutualRooms(UserId userId, String from, Integer limit);
}
