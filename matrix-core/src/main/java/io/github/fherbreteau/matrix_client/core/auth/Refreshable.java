package io.github.fherbreteau.matrix_client.core.auth;

/**
 * Represents an SDK authentication session that can refresh its credentials.
 *
 * <p>
 * This SDK abstraction has no standalone Matrix specification counterpart; refresh-capable implementations use the
 * Matrix refresh endpoint.
 */
public interface Refreshable {

    /**
     * Obtains replacement credentials for the current session.
     *
     * @throws RuntimeException if refreshing the session fails
     * @spec https://spec.matrix.org/v1.19/client-server-api/#post_matrixclientv3refresh POST /_matrix/client/v3/refresh
     */
    public void refresh();

}
