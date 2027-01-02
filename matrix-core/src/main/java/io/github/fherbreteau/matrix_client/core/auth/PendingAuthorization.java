package io.github.fherbreteau.matrix_client.core.auth;

import java.net.URI;

import io.github.fherbreteau.matrix_client.model.DeviceId;

/**
 * Authorization code grant waiting for the user. It holds the {@code state} and the PKCE verifier, which stay in
 * memory: keep it until the browser returns, and pass it back to the {@link OAuth2Login} that created it.
 *
 * @spec https://spec.matrix.org/v1.19/client-server-api/#authorisation-code-flow Authorisation code flow
 * @matrix.added v1.15
 */
public interface PendingAuthorization {

    /**
     * Returns the address to open in the browser of the user.
     *
     * @return the authorization request address
     */
    URI authorizationUri();

    /**
     * Returns the device that the authorization signs in.
     *
     * @return the device ID of the requested scope
     */
    DeviceId deviceId();

}
