package io.github.fherbreteau.matrix_client.core.auth;

import java.net.URI;

import io.github.fherbreteau.matrix_client.core.codec.JsonCodec;
import io.github.fherbreteau.matrix_client.core.transport.Transport;
import io.github.fherbreteau.matrix_client.model.auth.LoginRequest;

/**
 * Creates authentication strategies configured for a Matrix homeserver connection.
 *
 * <p>
 * This SDK abstraction has no direct Matrix specification counterpart; its factory methods select strategies that may
 * call authentication endpoints.
 */
public interface MatrixAuthenticationProvider {

    /**
     * Creates an authentication strategy for the supplied connection dependencies.
     *
     * @param baseUri   base URI of the homeserver
     * @param codec     codec used to encode and decode authentication payloads
     * @param transport transport used for authentication requests
     * @return an authentication strategy
     */
    public MatrixAuthentication create(URI baseUri, JsonCodec codec, Transport transport);

    /**
     * Creates a provider that authenticates with a username and password.
     *
     * @param username Matrix username or user identifier accepted by the login flow
     * @param password account password
     * @param refresh  whether to use refresh tokens when supported
     * @return a provider configured for password login
     */
    public static MatrixAuthenticationProvider withUsernamePassword(String username, String password, boolean refresh) {
        return new LoginAuthenticationProvider(username, password, refresh);
    }

    /**
     * Creates a provider that logs in with a login token, such as the {@code loginToken} returned by single sign-on.
     * The token is exchanged as soon as the client is built, as it can be used only once and expires quickly.
     *
     * @param loginToken the login token
     * @param refresh    whether to use refresh tokens when supported
     * @return a provider configured for token login
     * @throws NullPointerException if {@code loginToken} is {@code null}
     * @spec https://spec.matrix.org/v1.19/client-server-api/#post_matrixclientv3login POST /_matrix/client/v3/login
     */
    public static MatrixAuthenticationProvider withLoginToken(String loginToken, boolean refresh) {
        return new LoginAuthenticationProvider(LoginRequest.token(loginToken, refresh, null));
    }

    /**
     * Creates a provider that uses a supplied access token for the given user.
     *
     * @param username    Matrix user identifier associated with the access token
     * @param accessToken access token to send with authenticated requests
     * @return a provider configured for the fixed access token
     */
    public static MatrixAuthenticationProvider withFixedToken(String username, String accessToken) {
        return new FixedTokenAuthenticationProvider(username, accessToken);
    }
}