package io.github.fherbreteau.matrix_client.core;

import java.net.URI;
import java.util.List;
import java.util.Objects;
import java.util.ServiceLoader;
import java.util.ServiceConfigurationError;

import io.github.fherbreteau.matrix_client.core.appservice.ApplicationService;
import io.github.fherbreteau.matrix_client.core.auth.MatrixAuthenticationProvider;
import io.github.fherbreteau.matrix_client.core.auth.OAuth2Login;
import io.github.fherbreteau.matrix_client.core.auth.SsoAction;
import io.github.fherbreteau.matrix_client.core.codec.JsonCodec;
import io.github.fherbreteau.matrix_client.core.exception.MatrixException;
import io.github.fherbreteau.matrix_client.core.exception.OAuth2AuthenticationMatrixException;
import io.github.fherbreteau.matrix_client.core.exception.UnsupportedServerMatrixException;
import io.github.fherbreteau.matrix_client.core.internal.ApplicationServiceImpl;
import io.github.fherbreteau.matrix_client.core.internal.MatrixClientImpl;
import io.github.fherbreteau.matrix_client.core.internal.OAuth2LoginImpl;
import io.github.fherbreteau.matrix_client.core.internal.RetryingTransport;
import io.github.fherbreteau.matrix_client.core.internal.SsoRedirect;
import io.github.fherbreteau.matrix_client.core.transport.Transport;

/**
 * Configures and creates a {@link MatrixClient}.
 * <p>
 * This builder and its SPI configuration are SDK abstractions and have no direct Matrix specification references.
 * Instances are mutable and are not specified as thread-safe.
 */
public class MatrixClientFactory {

    private final URI baseUrl;
    private boolean discover;
    private JsonCodec jsonCodec;
    private Transport transport;
    private boolean ownsTransport;
    private MatrixAuthenticationProvider authenticator;
    private RetryPolicy retryPolicy;

    private MatrixClientFactory(URI baseUrl) {
        this.baseUrl = Objects.requireNonNull(baseUrl);
    }

    /**
     * Selects the JSON codec used by the client; passing {@code null} restores service-loader selection at build time.
     *
     * @param codec codec to use, or {@code null} to select an implementation with {@link ServiceLoader}
     * @return this factory for method chaining
     */
    public MatrixClientFactory jsonCodec(JsonCodec codec) {
        jsonCodec = codec;
        return this;
    }

    /**
     * Selects the JSON codec used by the client; this compatibility alias is equivalent to
     * {@link #jsonCodec(JsonCodec)}.
     *
     * @param codec codec to use, or {@code null} to select an implementation with {@link ServiceLoader}
     * @return this factory for method chaining
     */
    public MatrixClientFactory jsonCodex(JsonCodec codec) {
        return jsonCodec(codec);
    }

    /**
     * Selects the HTTP transport used by the client; passing {@code null} restores service-loader selection at build
     * time.
     *
     * @param transport transport to use, or {@code null} to select an implementation with {@link ServiceLoader}
     * @return this factory for method chaining
     */
    public MatrixClientFactory transport(Transport transport) {
        this.transport = transport;
        ownsTransport = false;
        return this;
    }

    /**
     * Makes the client, or the application service and all its clients, send a rate-limited request again as the policy
     * allows. It applies to every request with a body that can be sent again, including those of authentication,
     * discovery and {@code /sync}. Closing the client or the application service ends the pending delays. No request is
     * retried by default.
     *
     * @param policy retry policy, or {@code null} to not retry
     * @return this factory for method chaining
     * @spec https://spec.matrix.org/v1.19/client-server-api/#rate-limiting Rate limiting
     */
    public MatrixClientFactory retryPolicy(RetryPolicy policy) {
        retryPolicy = policy;
        return this;
    }

    /**
     * Enables or disables Matrix server discovery.
     *
     * @param discover whether discovery is enabled
     * @return this factory for method chaining
     */
    public MatrixClientFactory discover(boolean discover) {
        this.discover = discover;
        return this;
    }

    /**
     * Selects the authentication provider used by the client; a {@code null} value causes {@link #build()} to fail.
     *
     * @param authenticator authentication provider to use, or {@code null} to leave it unconfigured
     * @return this factory for method chaining
     */
    public MatrixClientFactory authenticator(MatrixAuthenticationProvider authenticator) {
        this.authenticator = authenticator;
        return this;
    }

    /**
     * Configures username-and-password authentication without token refresh.
     *
     * @param username Matrix account username
     * @param password account password
     * @return this factory for method chaining
     */
    public MatrixClientFactory withUsernamePassword(String username, String password) {
        return withUsernamePassword(username, password, false);
    }

    /**
     * Configures username-and-password authentication, optionally enabling token refresh.
     *
     * @param username Matrix account username
     * @param password account password
     * @param refresh  whether to use refreshable authentication tokens
     * @return this factory for method chaining
     */
    public MatrixClientFactory withUsernamePassword(String username, String password, boolean refresh) {
        return authenticator(MatrixAuthenticationProvider.withUsernamePassword(username, password, refresh));
    }

    /**
     * Configures authentication with a fixed access token.
     *
     * @param userId      Matrix user identifier associated with the token
     * @param accessToken access token
     * @return this factory for method chaining
     */
    public MatrixClientFactory withAccessToken(String userId, String accessToken) {
        return authenticator(MatrixAuthenticationProvider.withFixedToken(userId, accessToken));
    }

    /**
     * Configures login with the {@code loginToken} returned by single sign-on, without token refresh. {@link #build()}
     * sends the login request.
     *
     * @param loginToken the login token
     * @return this factory for method chaining
     * @spec https://spec.matrix.org/v1.19/client-server-api/#post_matrixclientv3login POST /_matrix/client/v3/login
     */
    public MatrixClientFactory withLoginToken(String loginToken) {
        return authenticator(MatrixAuthenticationProvider.withLoginToken(loginToken, false));
    }

    /**
     * Returns the address that the browser of the user opens to sign in with single sign-on. The homeserver redirects
     * the browser back to {@code redirectUrl} with a {@code loginToken} parameter, to pass to
     * {@link #withLoginToken(String)}. No credentials are sent; a request is made only to run discovery when it is
     * enabled. The action is {@code login}.
     *
     * <p>
     * Do not keep the homeserver address in {@code redirectUrl} or anywhere another process can change it, and add an
     * unguessable identifier to {@code redirectUrl} to reject callbacks that you did not start.
     *
     * @param redirectUrl      where the homeserver sends the user back
     * @param identityProvider {@code id} of an identity provider of the {@code m.login.sso} flow, or {@code null}
     * @return the redirect address
     * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv3loginssoredirect GET
     *       /_matrix/client/v3/login/sso/redirect
     * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv3loginssoredirectidpid GET
     *       /_matrix/client/v3/login/sso/redirect/{idpId}
     */
    public URI ssoRedirectUri(URI redirectUrl, String identityProvider) {
        return ssoRedirectUri(redirectUrl, identityProvider, SsoAction.LOGIN);
    }

    /**
     * Same as {@link #ssoRedirectUri(URI, String)}, for a sign-in or a registration. Homeservers older than v1.18
     * ignore the action.
     *
     * @param redirectUrl      where the homeserver sends the user back
     * @param identityProvider {@code id} of an identity provider, or {@code null}
     * @param action           what the user wants to do
     * @return the redirect address
     * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv3loginssoredirect GET
     *       /_matrix/client/v3/login/sso/redirect
     * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv3loginssoredirectidpid GET
     *       /_matrix/client/v3/login/sso/redirect/{idpId}
     * @matrix.changed v1.18 Added the {@code action} parameter.
     */
    public URI ssoRedirectUri(URI redirectUrl, String identityProvider, SsoAction action) {
        Objects.requireNonNull(redirectUrl, "redirectUrl");
        Objects.requireNonNull(action, "action");
        URI homeserver = discover ? discoverHomeserver() : baseUrl;
        return SsoRedirect.address(homeserver, redirectUrl, identityProvider, action);
    }

    private URI discoverHomeserver() {
        boolean loaded = transport == null;
        loadImplementations();
        try {
            return SsoRedirect.discover(baseUrl, jsonCodec, requestTransport());
        } finally {
            // A transport loaded for this call only is released: build() loads its own
            if (loaded) {
                transport.close();
                transport = null;
                ownsTransport = false;
            }
        }
    }

    /**
     * Prepares a sign-in with the OAuth 2.0 API, loading a JSON codec and HTTP transport as {@link #build()} does. It
     * runs discovery when enabled, reads the server versions and then the metadata of the authorization server. No
     * authentication provider may be configured.
     *
     * @return the sign-in, to close if no client is obtained from it
     * @throws OAuth2AuthenticationMatrixException if the homeserver does not support the OAuth 2.0 API
     * @throws UnsupportedServerMatrixException    if the homeserver advertises no specification version v1.10 or later
     * @throws MatrixException                     if the metadata cannot be read
     * @throws IllegalStateException               if an authenticator is configured, or if automatic discovery finds
     *                                                 zero or multiple implementations of an SPI
     * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv1auth_metadata GET
     *       /_matrix/client/v1/auth_metadata
     * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientversions GET /_matrix/client/versions
     * @matrix.added v1.15
     */
    public OAuth2Login oauth2Login() {
        if (authenticator != null) {
            throw new IllegalStateException("OAuth 2.0 sign-in does not use an authentication provider");
        }
        loadImplementations();
        try {
            return OAuth2LoginImpl.create(baseUrl, discover, jsonCodec, requestTransport(), ownsTransport);
        } catch (Exception failure) {
            closeOwnedTransportOnFailure(failure);
            throw failure;
        }
    }

    /**
     * Builds the configured client, loading a JSON codec and HTTP transport with {@link ServiceLoader} when not
     * explicitly selected. Building sends {@code GET /_matrix/client/versions}, after discovery when it is enabled.
     *
     * @return a configured Matrix client
     * @throws UnsupportedServerMatrixException if the homeserver advertises no specification version v1.10 or later
     * @throws MatrixException                  if the server versions cannot be read
     * @throws IllegalStateException            if no authenticator is configured, or if automatic discovery finds zero
     *                                              or multiple implementations of an SPI
     * @throws ServiceConfigurationError        if an SPI provider cannot be loaded
     * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientversions GET /_matrix/client/versions
     */
    public MatrixClient build() {
        loadImplementations();
        if (authenticator == null) {
            IllegalStateException failure = new IllegalStateException("MatrixAuthenticatorProvider is required");
            closeOwnedTransportOnFailure(failure);
            throw failure;
        }
        try {
            return new MatrixClientImpl(baseUrl, discover, jsonCodec, requestTransport(), authenticator, ownsTransport);
        } catch (Exception failure) {
            closeOwnedTransportOnFailure(failure);
            throw failure;
        }
    }

    /**
     * Builds an application service authenticated with its {@code as_token}, loading a JSON codec and HTTP transport as
     * {@link #build()} does. Discovery, when enabled, runs once for all the clients of the application service.
     * {@code GET /_matrix/client/versions} is sent without authentication and then with the token. A failure of the
     * second request is only logged and the first answer is kept, so an invalid token is not detected here.
     *
     * @param asToken the {@code as_token} of the registration
     * @return the application service
     * @throws IllegalArgumentException         if {@code asToken} is {@code null} or blank
     * @throws UnsupportedServerMatrixException if the homeserver advertises no specification version v1.10 or later
     * @throws MatrixException                  if the server versions cannot be read
     * @throws IllegalStateException            if an authenticator is configured, or if automatic discovery finds zero
     *                                              or multiple implementations of an SPI
     * @throws ServiceConfigurationError        if an SPI provider cannot be loaded
     * @spec https://spec.matrix.org/v1.19/application-service-api/#identity-assertion Identity assertion
     * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientversions GET /_matrix/client/versions
     */
    public ApplicationService applicationService(String asToken) {
        if (asToken == null || asToken.isBlank()) {
            throw new IllegalArgumentException("asToken is required");
        }
        if (authenticator != null) {
            throw new IllegalStateException("An application service authenticates with its as_token only");
        }
        loadImplementations();
        try {
            return new ApplicationServiceImpl(baseUrl, discover, jsonCodec, requestTransport(), asToken, ownsTransport);
        } catch (Exception failure) {
            closeOwnedTransportOnFailure(failure);
            throw failure;
        }
    }

    private Transport requestTransport() {
        return retryPolicy == null ? transport : new RetryingTransport(transport, jsonCodec, retryPolicy);
    }

    private void loadImplementations() {
        if (jsonCodec == null) {
            jsonCodec = loadCodecFromServices();
        }
        if (transport == null) {
            transport = loadTransportFromServices();
            ownsTransport = true;
        }
    }

    private void closeOwnedTransportOnFailure(Throwable failure) {
        if (ownsTransport) {
            try {
                transport.close();
            } catch (Exception closeFailure) {
                failure.addSuppressed(closeFailure);
            }
        }
    }

    private JsonCodec loadCodecFromServices() {
        ServiceLoader<JsonCodec> loader = ServiceLoader.load(JsonCodec.class);
        List<JsonCodec> codecs = loader.stream().map(p -> p.get()).toList();
        if (codecs.isEmpty()) {
            throw new IllegalStateException(
                    "No Json Codec found! At least one json codec must be available in classpath");
        }
        if (codecs.size() > 1) {
            throw new IllegalStateException(
                    "Too many Json Codec found! use jsonCodec(JsonCodec codec) to specify implementation to use");
        }
        return codecs.getFirst();
    }

    private Transport loadTransportFromServices() {
        ServiceLoader<Transport> loader = ServiceLoader.load(Transport.class);
        List<Transport> executors = loader.stream().map(p -> p.get()).toList();
        if (executors.isEmpty()) {
            throw new IllegalStateException(
                    "No Http Transport found! At least one http transport must be available in classpath");
        }
        if (executors.size() > 1) {
            throw new IllegalStateException(
                    "Too many Http Transport found! use transport(HttpTransport transport) to specify implementation to use");
        }
        return executors.getFirst();
    }

    /**
     * Creates a client factory for an HTTP or HTTPS homeserver base URI.
     *
     * @param baseUri base URI of the homeserver
     * @return a factory configured with the supplied base URI
     * @throws IllegalArgumentException if {@code baseUri} is {@code null} or uses a scheme other than {@code http} or
     *                                      {@code https}
     */
    public static MatrixClientFactory factory(URI baseUri) {
        if (baseUri == null) {
            throw new IllegalArgumentException("baseUrl is required");
        }
        if (!List.of("http", "https").contains(baseUri.getScheme())) {
            throw new IllegalArgumentException("Unsupported Scheme. Only http or https are supported");
        }
        return new MatrixClientFactory(baseUri);
    }

    /**
     * Creates a client factory from an HTTP or HTTPS homeserver URL.
     *
     * @param baseUrl absolute base URL of the homeserver
     * @return a factory configured with the parsed URL
     * @throws IllegalArgumentException if {@code baseUrl} is {@code null}, blank, syntactically invalid, or uses a
     *                                      scheme other than {@code http} or {@code https}
     */
    public static MatrixClientFactory factory(String baseUrl) {
        if (baseUrl == null || baseUrl.isBlank()) {
            throw new IllegalArgumentException("baseUrl is required");
        }
        URI uri = URI.create(baseUrl);

        return MatrixClientFactory.factory(uri);
    }
}
