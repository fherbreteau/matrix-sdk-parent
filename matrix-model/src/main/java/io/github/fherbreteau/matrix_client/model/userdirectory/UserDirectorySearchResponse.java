package io.github.fherbreteau.matrix_client.model.userdirectory;

import io.github.fherbreteau.matrix_client.model.ModelValues;
import static java.util.Objects.requireNonNull;

import java.net.URI;
import java.util.List;

import io.github.fherbreteau.matrix_client.model.UserId;

/**
 * Result of a search in the user directory of the homeserver.
 *
 * @param results the users found, ordered by rank and then by whether profile information is available
 * @param limited whether the result list has been truncated by the requested limit
 * @spec https://spec.matrix.org/v1.19/client-server-api/#post_matrixclientv3user_directorysearch POST
 *       /_matrix/client/v3/user_directory/search
 */
public record UserDirectorySearchResponse(List<User> results, boolean limited) {

    /**
     * Creates a user directory search result.
     *
     * @param results the users found
     * @param limited whether the result list has been truncated
     * @throws NullPointerException if {@code results} is {@code null}
     */
    public UserDirectorySearchResponse {
        results = ModelValues.immutableValue(results);

        requireNonNull(results);
    }

    /**
     * User found in the user directory.
     *
     * @param userId      the Matrix user ID of the user
     * @param displayName the display name of the user; {@code null} if none exists
     * @param avatarUrl   the {@code mxc://} URI of the avatar of the user; {@code null} if none exists
     * @spec https://spec.matrix.org/v1.19/client-server-api/#post_matrixclientv3user_directorysearch_response-200_user
     *       User directory search User
     */
    public record User(UserId userId, String displayName, URI avatarUrl) {

        /**
         * Creates a user directory entry.
         *
         * @param userId      the Matrix user ID of the user
         * @param displayName the display name of the user
         * @param avatarUrl   the {@code mxc://} URI of the avatar of the user
         * @throws NullPointerException if {@code userId} is {@code null}
         */
        public User {
            requireNonNull(userId);
        }
    }
}
