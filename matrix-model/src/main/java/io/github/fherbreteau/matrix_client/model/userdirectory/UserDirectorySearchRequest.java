package io.github.fherbreteau.matrix_client.model.userdirectory;

import static java.util.Objects.requireNonNull;

/**
 * Request body of a search in the user directory of the homeserver.
 *
 * @param searchTerm the term to look for, matched case-insensitively against user IDs and display names
 * @param limit      the maximum number of results to return; {@code null} for the specification default, {@code 10}
 * @spec https://spec.matrix.org/v1.19/client-server-api/#post_matrixclientv3user_directorysearch POST
 *       /_matrix/client/v3/user_directory/search
 */
public record UserDirectorySearchRequest(String searchTerm, Integer limit) {

    /**
     * Creates a user directory search request.
     *
     * @param searchTerm the term to look for
     * @param limit      the maximum number of results to return
     * @throws NullPointerException if {@code searchTerm} is {@code null}
     */
    public UserDirectorySearchRequest {
        requireNonNull(searchTerm);
    }
}
