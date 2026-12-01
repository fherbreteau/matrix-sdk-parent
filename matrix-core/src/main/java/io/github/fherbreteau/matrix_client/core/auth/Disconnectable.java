package io.github.fherbreteau.matrix_client.core.auth;

/**
 * Provides operations for ending the current Matrix login session.
 *
 * <p>
 * This SDK abstraction combines the Matrix single-device and all-device logout operations.
 */
public interface Disconnectable {

    /**
     * Ends the current device's login session.
     *
     * @throws RuntimeException if the homeserver rejects the logout request or communication fails
     * @spec https://spec.matrix.org/v1.19/client-server-api/#post_matrixclientv3logout POST /_matrix/client/v3/logout
     */
    void logout();

    /**
     * Ends all login sessions for the current user.
     *
     * @throws RuntimeException if the homeserver rejects the logout request or communication fails
     * @spec https://spec.matrix.org/v1.19/client-server-api/#post_matrixclientv3logoutall POST
     *       /_matrix/client/v3/logout/all
     */
    void logoutAllDevices();

}
