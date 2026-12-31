package io.github.fherbreteau.matrix_client.core.internal;

import static java.util.Objects.requireNonNull;

import java.net.URI;
import java.util.Map;

import io.github.fherbreteau.matrix_client.core.codec.JsonCodec;
import io.github.fherbreteau.matrix_client.core.transport.Response;
import io.github.fherbreteau.matrix_client.core.transport.Transport;
import io.github.fherbreteau.matrix_client.model.RoomId;
import io.github.fherbreteau.matrix_client.model.discovery.ServerDiscoveryInformation;

/**
 * Connection state shared by clients: one discovery, one codec, one transport and one view of the server versions.
 * Immutable references to thread-safe objects, whatever the number of identities using it.
 */
record MatrixContext(URI wellknownUri, URI baseUri, JsonCodec codec, Transport transport, EventMapperImpl eventMapper,
        ServerCompatibility compatibility, Map<RoomId, String> roomVersionCache) {

    /** Runs discovery when asked to, then reads the server versions without authentication. */
    static MatrixContext create(URI baseUri, boolean discover, JsonCodec codec, Transport transport) {
        requireNonNull(codec, "Json codec is required");
        requireNonNull(transport, "Http transport is required");
        URI resolved = resolveBaseUri(discover, baseUri, codec, transport);
        ServerCompatibility compatibility = new ServerCompatibility(resolved, codec, transport);
        compatibility.discover();
        return new MatrixContext(baseUri, resolved, codec, transport, new EventMapperImpl(), compatibility,
                RoomVersions.newCache());
    }

    /**
     * The same connection for a client with its own session: it starts from the known server versions, and reading them
     * again after its login does not change those of the other clients.
     */
    MatrixContext forNewSession() {
        return new MatrixContext(wellknownUri, baseUri, codec, transport, eventMapper, compatibility.copy(),
                roomVersionCache);
    }

    /** The same connection seeing other server versions, such as those of a virtual user. */
    MatrixContext withCompatibility(ServerCompatibility other) {
        return new MatrixContext(wellknownUri, baseUri, codec, transport, eventMapper, other, roomVersionCache);
    }

    private static URI resolveBaseUri(boolean discover, URI baseUri, JsonCodec codec, Transport transport) {
        if (!discover) {
            return baseUri;
        }
        URI discoveryUri = UriBuilder.fromBase(baseUri).path("/.well-known/matrix/client").build();
        Response response = transport.get(discoveryUri, null);
        if (response.isSuccess()) {
            ServerDiscoveryInformation wellknown = codec.deserialize(response.body(), ServerDiscoveryInformation.class);
            ServerDiscoveryInformation.HomeServerInfo server = wellknown.homeServer();
            if (server == null) {
                return baseUri;
            }
            URI homeServer = server.baseUrl();
            if (homeServer == null) {
                return baseUri;
            }
            return homeServer;
        }
        return baseUri;
    }
}
