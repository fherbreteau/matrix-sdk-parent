package io.github.fherbreteau.matrix_client.core.internal;

import java.net.URI;
import java.util.List;
import java.util.Map;
import static java.util.Objects.requireNonNull;

import java.beans.Visibility;

import io.github.fherbreteau.matrix_client.core.MatrixClient;
import io.github.fherbreteau.matrix_client.core.RoomManagement;
import io.github.fherbreteau.matrix_client.core.Synchronizer;
import io.github.fherbreteau.matrix_client.core.UserManagement;
import io.github.fherbreteau.matrix_client.core.auth.MatrixAuthentication;
import io.github.fherbreteau.matrix_client.core.auth.MatrixAuthenticationProvider;
import io.github.fherbreteau.matrix_client.core.codec.JsonCodec;
import io.github.fherbreteau.matrix_client.core.exception.NotFoundMatrixException;
import io.github.fherbreteau.matrix_client.core.transport.HttpResponse;
import io.github.fherbreteau.matrix_client.core.transport.HttpTransport;
import io.github.fherbreteau.matrix_client.model.room.membership.Invite3pid;
import io.github.fherbreteau.matrix_client.model.discovery.VersionsResponse;
import io.github.fherbreteau.matrix_client.model.capabilities.CapabilitiesResponse;
import io.github.fherbreteau.matrix_client.model.room.Preset;
import io.github.fherbreteau.matrix_client.model.room.directory.PublicRoomsRequest;
import io.github.fherbreteau.matrix_client.model.room.directory.PublicRoomsResponse;
import io.github.fherbreteau.matrix_client.model.RoomAlias;
import io.github.fherbreteau.matrix_client.model.RoomId;
import io.github.fherbreteau.matrix_client.model.RoomIdOrAlias;
import io.github.fherbreteau.matrix_client.model.sync.SyncResponse.RoomSummary;
import io.github.fherbreteau.matrix_client.model.room.membership.ThirdPartySigned;
import io.github.fherbreteau.matrix_client.model.UserId;
import io.github.fherbreteau.matrix_client.model.auth.AuthMetadataResponse;
import io.github.fherbreteau.matrix_client.model.auth.LoginFlowsResponse;
import io.github.fherbreteau.matrix_client.model.discovery.PolicyServerInformation;
import io.github.fherbreteau.matrix_client.model.discovery.ServerDiscoveryInformation;
import io.github.fherbreteau.matrix_client.model.discovery.ServerSupportInformation;
import io.github.fherbreteau.matrix_client.model.events.StateEvent;
import io.github.fherbreteau.matrix_client.model.events.state.room.Create;
import io.github.fherbreteau.matrix_client.model.events.state.room.PowerLevels;

public class MatrixClientImpl implements MatrixClient {

    private final URI baseUri;
    private final URI wellknownUri;
    private final JsonCodec codec;
    private final HttpTransport transport;
    private final MatrixAuthentication authentication;

    public MatrixClientImpl(URI baseUri, boolean discover, JsonCodec codec, HttpTransport transport,
            MatrixAuthenticationProvider authenticator) {
        this.codec = requireNonNull(codec, "Json codec is required");
        this.transport = requireNonNull(transport, "Http transport is required");
        requireNonNull(authenticator, "Authenticator is required");
        this.wellknownUri = baseUri;
        this.baseUri = resolveBaseUri(discover, baseUri, codec, transport);
        authentication = authenticator.create(baseUri, codec, transport);
    }

    private static URI resolveBaseUri(boolean discover, URI baseUri, JsonCodec codec, HttpTransport transport) {
        if (!discover) {
            return baseUri;
        }
        URI discoveryUri = baseUri.resolve("/.well-known/matrix/client");
        HttpResponse response = transport.get(discoveryUri, null);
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

    public URI baseUri() {
        return baseUri;
    }

    @Override
    public ServerDiscoveryInformation getServerDiscoveryInformation() {
        URI discoveryUri = wellknownUri.resolve("/.well-known/matrix/client");
        try {
            HttpResponse response = transport.get(discoveryUri, null);
            if (response.isSuccess()) {
                return codec.deserialize(response.body(), ServerDiscoveryInformation.class);
            }
            return null;
        } catch (NotFoundMatrixException e) {
            return null;
        }
    }

    @Override
    public ServerSupportInformation getServerSupportInformation() {
        URI supportUri = wellknownUri.resolve("/.well-known/matrix/support");
        try {
            HttpResponse response = transport.get(supportUri, null);
            if (response.isSuccess()) {
                return codec.deserialize(response.body(), ServerSupportInformation.class);
            }
            return null;
        } catch (NotFoundMatrixException e) {
            return null;
        }
    }

    @Override
    public PolicyServerInformation getPolicyServer() {
        URI supportUri = wellknownUri.resolve("/.well-known/matrix/policy_server");
        try {
            HttpResponse response = transport.get(supportUri, null);
            if (response.isSuccess()) {
                return codec.deserialize(response.body(), PolicyServerInformation.class);
            }
            return null;
        } catch (NotFoundMatrixException e) {
            return null;
        }
    }

    @Override
    public VersionsResponse getVersions() {
        URI versionsUri = baseUri.resolve("_matrix/client/versions");
        try {
            Map<String, String> authHeaders = getAuthenticationHeaders(false);
            HttpResponse response = transport.get(versionsUri, authHeaders);
            if (response.isSuccess()) {
                return codec.deserialize(response.body(), VersionsResponse.class);
            }
            return null;
        } catch (NotFoundMatrixException e) {
            return null;
        }
    }

    private Map<String, String> getAuthenticationHeaders(boolean required) {
        return authentication.buildAuthenticationHeaders(required);
    }

    @Override
    public CapabilitiesResponse getCapabilities() {
        // TODO Auto-generated method stub
        throw new UnsupportedOperationException("Unimplemented method 'getCapabilities'");
    }

    @Override
    public LoginFlowsResponse getLegacyLogins() {
        // TODO Auto-generated method stub
        throw new UnsupportedOperationException("Unimplemented method 'getLegacyLogins'");
    }

    @Override
    public AuthMetadataResponse getAuthMetadata() {
        // TODO Auto-generated method stub
        throw new UnsupportedOperationException("Unimplemented method 'getAuthMetadata'");
    }

    @Override
    public UserManagement userManagement() {
        // TODO Auto-generated method stub
        throw new UnsupportedOperationException("Unimplemented method 'userManagement'");
    }

    @Override
    public Synchronizer syncClient() {
        // TODO Auto-generated method stub
        throw new UnsupportedOperationException("Unimplemented method 'syncClient'");
    }

    @Override
    public RoomManagement createRoom(Create creationContent, List<StateEvent> initialState, List<UserId> invite,
            List<Invite3pid> invite3pid, boolean isDirect, String name, PowerLevels powerLevelContentOverride,
            Preset preset, String roomAliasName, String roomVersion, String topic, Visibility visibility) {
        // TODO Auto-generated method stub
        throw new UnsupportedOperationException("Unimplemented method 'createRoom'");
    }

    @Override
    public RoomManagement getRoomById(RoomId roomId) {
        // TODO Auto-generated method stub
        throw new UnsupportedOperationException("Unimplemented method 'getRoomById'");
    }

    @Override
    public RoomManagement getRoomByAlias(RoomAlias roomAlias) {
        // TODO Auto-generated method stub
        throw new UnsupportedOperationException("Unimplemented method 'getRoomByAlias'");
    }

    @Override
    public List<RoomManagement> getJoinedRooms() {
        // TODO Auto-generated method stub
        throw new UnsupportedOperationException("Unimplemented method 'getJoinedRooms'");
    }

    @Override
    public PublicRoomsResponse getPublicRooms(int limit, String server, String since) {
        // TODO Auto-generated method stub
        throw new UnsupportedOperationException("Unimplemented method 'getPublicRooms'");
    }

    @Override
    public PublicRoomsResponse findPublicRooms(PublicRoomsRequest.Filter filter, boolean includeAllNetwork, int limit,
            String server, String since, String thirdPartyInstanceId) {
        // TODO Auto-generated method stub
        throw new UnsupportedOperationException("Unimplemented method 'findPublicRooms'");
    }

    @Override
    public RoomSummary getRoomSummary(RoomIdOrAlias roomIdOrAlias, List<String> via) {
        // TODO Auto-generated method stub
        throw new UnsupportedOperationException("Unimplemented method 'getRoomSummary'");
    }

    @Override
    public RoomManagement joinRoom(RoomIdOrAlias roomIdOrAlias, String reason, ThirdPartySigned thirdPartySigned,
            List<String> via) {
        // TODO Auto-generated method stub
        throw new UnsupportedOperationException("Unimplemented method 'joinRoom'");
    }

    @Override
    public RoomManagement knockRoom(RoomIdOrAlias roomIdOrAlias, String reason, ThirdPartySigned thirdPartySigned,
            List<String> via) {
        // TODO Auto-generated method stub
        throw new UnsupportedOperationException("Unimplemented method 'knockRoom'");
    }
}