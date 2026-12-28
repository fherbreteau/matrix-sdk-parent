package io.github.fherbreteau.matrix_client.core;

import io.github.fherbreteau.matrix_client.core.exception.MatrixException;
import io.github.fherbreteau.matrix_client.model.UserId;
import io.github.fherbreteau.matrix_client.model.room.MutualRoomsResponse;
import io.github.fherbreteau.matrix_client.model.userdirectory.UserDirectorySearchRequest;
import io.github.fherbreteau.matrix_client.model.userdirectory.UserDirectorySearchResponse;

/**
 * Provides user-directory search and mutual-room operations.
 * <p>
 * These endpoints require authentication; homeserver error responses, including rate limiting, are reported as
 * {@link MatrixException}.
 */
public interface UserDirectoryManagement {

    /**
     * Searches the homeserver's user directory using the supplied criteria.
     *
     * @param request search criteria and result limit
     * @return matching users and any limited-result indication
     * @throws MatrixException      if the request fails or its response cannot be decoded
     * @throws NullPointerException if {@code request} is {@code null}
     * @spec https://spec.matrix.org/v1.19/client-server-api/#post_matrixclientv3user_directorysearch POST
     *       /_matrix/client/v3/user_directory/search
     */
    UserDirectorySearchResponse search(UserDirectorySearchRequest request);

    /**
     * Retrieves rooms shared by the authenticated user and another user.
     *
     * @param userId user whose shared rooms to list
     * @param from   pagination token, or {@code null} to start from the first page
     * @param limit  maximum number of rooms, or {@code null} to leave it unspecified
     * @return shared rooms and pagination information
     * @throws MatrixException               if the request fails or its response cannot be decoded
     * @throws NullPointerException          if {@code userId} is {@code null}
     * @throws UnsupportedOperationException if the client belongs to an application service, because the endpoint names
     *                                           the other user with the parameter of identity assertion; no request is
     *                                           sent
     * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv1mutual_rooms GET
     *       /_matrix/client/v1/mutual_rooms
     * @matrix.added v1.19
     */
    MutualRoomsResponse getMutualRooms(UserId userId, String from, Integer limit);
}
