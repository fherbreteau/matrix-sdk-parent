package io.github.fherbreteau.matrix_client.model.discovery;

import io.github.fherbreteau.matrix_client.model.ModelValues;
import static java.util.Objects.requireNonNull;

import java.net.URI;
import java.util.Map;

/**
 * Client configuration published by a domain at {@code /.well-known/matrix/client}, which tells clients the base URL of
 * the homeserver behind a server name.
 *
 * @param homeServer     the homeserver to use ({@code m.homeserver}); required by the specification
 * @param identityServer the identity server to use ({@code m.identity_server}); {@code null} if none
 * @param other          the other properties of the document, such as client-specific settings, keyed by property name;
 *                           never {@code null}, and unmodifiable
 * @spec https://spec.matrix.org/v1.19/client-server-api/#getwell-knownmatrixclient GET /.well-known/matrix/client
 * @spec https://spec.matrix.org/v1.19/client-server-api/#server-discovery Server Discovery
 */
public record ServerDiscoveryInformation(HomeServerInfo homeServer, IdentityServerInfo identityServer,
        Map<String, Object> other) {

    /**
     * Creates the client configuration of a domain.
     *
     * @param homeServer     the homeserver to use
     * @param identityServer the identity server to use
     * @param other          the other properties of the document; {@code null} is replaced by an empty map, and the map
     *                           is copied
     * @throws NullPointerException if {@code homeServer} is {@code null}, or if {@code other} contains a {@code null}
     *                                  key or value
     */
    public ServerDiscoveryInformation {
        other = ModelValues.immutableValue(other);

        requireNonNull(homeServer);
        other = other != null ? Map.copyOf(other) : Map.of();
    }

    /**
     * Homeserver to use for the Client-Server API.
     *
     * @param baseUrl the base URL of the homeserver for Client-Server API requests
     * @spec https://spec.matrix.org/v1.19/client-server-api/#getwell-knownmatrixclient_response-200_homeserver-information
     *       Homeserver Information
     */
    public record HomeServerInfo(URI baseUrl) {

        /**
         * Creates the homeserver information.
         *
         * @param baseUrl the base URL of the homeserver
         * @throws NullPointerException if {@code baseUrl} is {@code null}
         */
        public HomeServerInfo {
            requireNonNull(baseUrl);
        }
    }

    /**
     * Identity server to use.
     *
     * @param baseUrl the base URL of the identity server
     * @spec https://spec.matrix.org/v1.19/client-server-api/#getwell-knownmatrixclient_response-200_identity-server-information
     *       Identity Server Information
     */
    public record IdentityServerInfo(URI baseUrl) {

        /**
         * Creates the identity server information.
         *
         * @param baseUrl the base URL of the identity server
         * @throws NullPointerException if {@code baseUrl} is {@code null}
         */
        public IdentityServerInfo {
            requireNonNull(baseUrl);
        }
    }
}