package io.github.fherbreteau.matrix_client.core.auth;

import java.net.URI;
import java.util.concurrent.CompletableFuture;

import io.github.fherbreteau.matrix_client.core.MatrixClient;
import io.github.fherbreteau.matrix_client.core.exception.MatrixException;
import io.github.fherbreteau.matrix_client.model.DeviceId;
import io.github.fherbreteau.matrix_client.model.auth.AuthMetadataResponse;
import io.github.fherbreteau.matrix_client.model.auth.ClientRegistrationRequest;
import io.github.fherbreteau.matrix_client.model.auth.ClientRegistrationResponse;

/**
 * Signs a user in with the OAuth 2.0 API of the homeserver. The application opens the browser and receives the
 * redirect: the SDK does neither.
 *
 * <p>
 * A sign-in produces one client, which then owns the transport loaded by the SDK: once it has, only {@link #close()}
 * may be called, and it does nothing. Closing before that releases the transport.
 *
 * <p>
 * The client keeps its tokens in memory and refreshes the access token when the homeserver answers
 * {@code M_UNKNOWN_TOKEN}. Its {@link MatrixClient#logout()} revokes the tokens, and
 * {@link MatrixClient#logoutAllDevices()} throws {@link UnsupportedOperationException}: a client signed in with OAuth
 * 2.0 must not use the legacy logout endpoints.
 *
 * <p>
 * Implementations are thread-safe.
 *
 * @spec https://spec.matrix.org/v1.19/client-server-api/#oauth-20-api OAuth 2.0 API
 * @matrix.added v1.15
 */
public interface OAuth2Login extends AutoCloseable {

    /**
     * Returns the metadata of the authorization server, read when this object was created.
     *
     * @return the server metadata
     * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv1auth_metadata GET
     *       /_matrix/client/v1/auth_metadata
     */
    AuthMetadataResponse metadata();

    /**
     * Registers the application with the authorization server.
     *
     * @param request the client metadata
     * @return the registered client, with its identifier
     * @throws MatrixException if the server has no registration endpoint or refuses the registration, with the OAuth
     *                             2.0 error code as code
     * @spec https://spec.matrix.org/v1.19/client-server-api/#client-registration Client registration
     */
    ClientRegistrationResponse register(ClientRegistrationRequest request);

    /**
     * Prepares an authorization code grant for a new device.
     *
     * @param clientId    identifier of the registered client
     * @param redirectUri one of the redirect URIs of the client
     * @return the pending authorization, with the address to open
     * @spec https://spec.matrix.org/v1.19/client-server-api/#authorisation-code-flow Authorisation code flow
     */
    default PendingAuthorization startAuthorization(String clientId, URI redirectUri) {
        return startAuthorization(clientId, redirectUri, null, null);
    }

    /**
     * Prepares an authorization code grant. No request is sent. PKCE with {@code S256} and a random {@code state} are
     * always used.
     *
     * @param clientId    identifier of the registered client
     * @param redirectUri one of the redirect URIs of the client
     * @param deviceId    device to sign in, or {@code null} to generate a new one; signing an existing device in again
     *                        invalidates its previous tokens
     * @param prompt      value of the {@code prompt} parameter, such as {@code create} to register an account, or
     *                        {@code null}
     * @return the pending authorization, with the address to open
     * @spec https://spec.matrix.org/v1.19/client-server-api/#authorisation-code-flow Authorisation code flow
     */
    PendingAuthorization startAuthorization(String clientId, URI redirectUri, DeviceId deviceId, String prompt);

    /**
     * Completes an authorization code grant with the address the browser was redirected to. The {@code state} is
     * checked before any request is sent.
     *
     * @param authorization the pending authorization
     * @param callback      the redirect address received by the application, with its parameters
     * @return the signed in client
     * @throws MatrixException          if the {@code state} does not match, the authorization was refused or the code
     *                                      cannot be exchanged
     * @throws IllegalArgumentException if {@code authorization} was not created by this API
     * @spec https://spec.matrix.org/v1.19/client-server-api/#authorisation-code-flow Authorisation code flow
     * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv3accountwhoami GET
     *       /_matrix/client/v3/account/whoami
     * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientversions GET /_matrix/client/versions
     */
    MatrixClient completeAuthorization(PendingAuthorization authorization, URI callback);

    /**
     * Starts a device authorization grant, for a device without a browser.
     *
     * @param clientId identifier of the registered client
     * @param deviceId device to sign in, or {@code null} to generate a new one
     * @return the pending authorization, with what to show to the user
     * @throws MatrixException if the server does not support this grant or refuses the request
     * @spec https://spec.matrix.org/v1.19/client-server-api/#device-authorisation-flow Device authorisation flow
     * @matrix.added v1.18
     */
    DeviceAuthorization startDeviceAuthorization(String clientId, DeviceId deviceId);

    /**
     * Polls the token endpoint until the user has answered. Polls are never closer than the interval of the server,
     * which grows by five seconds on {@code slow_down} and doubles when the server cannot be reached. The future fails
     * with a {@link MatrixException} whose code is {@code access_denied} or {@code expired_token}; cancelling it stops
     * the polling.
     *
     * @param authorization the pending authorization
     * @return a future completed with the signed in client
     * @throws IllegalArgumentException if {@code authorization} was not created by this API
     * @spec https://spec.matrix.org/v1.19/client-server-api/#device-authorisation-flow Device authorisation flow
     * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv3accountwhoami GET
     *       /_matrix/client/v3/account/whoami
     * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientversions GET /_matrix/client/versions
     * @matrix.added v1.18
     */
    CompletableFuture<MatrixClient> completeDeviceAuthorization(DeviceAuthorization authorization);

    /**
     * Releases the transport loaded by the SDK, unless a client now owns it.
     */
    @Override
    void close();

}
