package io.github.fherbreteau.matrix_client.core.internal;

import static java.lang.System.Logger.Level.INFO;

import java.net.URI;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import static java.util.Objects.requireNonNull;

import io.github.fherbreteau.matrix_client.core.AccountManagement;
import io.github.fherbreteau.matrix_client.core.DeviceManagement;
import io.github.fherbreteau.matrix_client.core.EncryptionManagement;
import io.github.fherbreteau.matrix_client.core.MatrixClient;
import io.github.fherbreteau.matrix_client.core.MediaManagement;
import io.github.fherbreteau.matrix_client.core.MessageSearchManagement;
import io.github.fherbreteau.matrix_client.core.PresenceManagement;
import io.github.fherbreteau.matrix_client.core.ProfileManagement;
import io.github.fherbreteau.matrix_client.core.PushManagement;
import io.github.fherbreteau.matrix_client.core.RoomManagement;
import io.github.fherbreteau.matrix_client.core.ServerAdminManagement;
import io.github.fherbreteau.matrix_client.core.SpaceManagement;
import io.github.fherbreteau.matrix_client.core.ThirdPartyManagement;
import io.github.fherbreteau.matrix_client.core.VoipManagement;
import io.github.fherbreteau.matrix_client.core.Synchronizer;
import io.github.fherbreteau.matrix_client.core.UserDataManagement;
import io.github.fherbreteau.matrix_client.core.UserDirectoryManagement;
import io.github.fherbreteau.matrix_client.core.UserManagement;
import io.github.fherbreteau.matrix_client.core.auth.Disconnectable;
import io.github.fherbreteau.matrix_client.core.auth.MatrixAuthentication;
import io.github.fherbreteau.matrix_client.core.auth.MatrixAuthenticationProvider;
import io.github.fherbreteau.matrix_client.core.auth.RefreshOnUnauthorizedTransport;
import io.github.fherbreteau.matrix_client.core.codec.JsonCodec;
import io.github.fherbreteau.matrix_client.core.codec.JsonSerializationMode;
import io.github.fherbreteau.matrix_client.core.exception.LegacyAuthenticationMatrixException;
import io.github.fherbreteau.matrix_client.core.exception.OAuth2AuthenticationMatrixException;
import io.github.fherbreteau.matrix_client.core.exception.RoomUpgradeRequiredMatrixException.Feature;
import io.github.fherbreteau.matrix_client.core.internal.model.JoinedRoomsResponse;
import io.github.fherbreteau.matrix_client.core.internal.model.ReasonBody;
import io.github.fherbreteau.matrix_client.core.internal.model.RoomIdBody;
import io.github.fherbreteau.matrix_client.core.transport.Response;
import io.github.fherbreteau.matrix_client.core.transport.Transport;
import io.github.fherbreteau.matrix_client.model.discovery.VersionsResponse;
import io.github.fherbreteau.matrix_client.model.events.EventMapper;
import io.github.fherbreteau.matrix_client.model.capabilities.CapabilitiesResponse;
import io.github.fherbreteau.matrix_client.model.room.CreateRoomRequest;
import io.github.fherbreteau.matrix_client.model.events.state.room.Create;
import io.github.fherbreteau.matrix_client.model.room.RoomSummaryResponse;
import io.github.fherbreteau.matrix_client.model.room.directory.PublicRoomsRequest;
import io.github.fherbreteau.matrix_client.model.room.directory.PublicRoomsResponse;
import io.github.fherbreteau.matrix_client.model.RoomAlias;
import io.github.fherbreteau.matrix_client.model.RoomId;
import io.github.fherbreteau.matrix_client.model.RoomIdOrAlias;
import io.github.fherbreteau.matrix_client.model.UserId;
import io.github.fherbreteau.matrix_client.model.room.membership.JoinRoomRequest;
import io.github.fherbreteau.matrix_client.model.room.membership.ThirdPartySigned;
import io.github.fherbreteau.matrix_client.model.auth.AuthMetadataResponse;
import io.github.fherbreteau.matrix_client.model.auth.LoginFlowsResponse;
import io.github.fherbreteau.matrix_client.model.auth.LoginRequest;
import io.github.fherbreteau.matrix_client.model.discovery.PolicyServerInformation;
import io.github.fherbreteau.matrix_client.model.discovery.ServerDiscoveryInformation;
import io.github.fherbreteau.matrix_client.model.discovery.ServerSupportInformation;

public class MatrixClientImpl implements MatrixClient {

    private static final System.Logger LOGGER = System.getLogger(MatrixClientImpl.class.getName());

    private final URI baseUri;
    private final URI wellknownUri;
    private final JsonCodec codec;
    private final Transport transport;
    private final Transport sharedTransport;
    private final MatrixAuthentication authentication;
    private final ErrorHandler errorHandler;
    private final EventMapperImpl eventMapper;
    private final boolean ownsTransport;
    private final ServerCompatibility compatibility;
    private final RoomVersions roomVersions;
    private final RequestIdentity identity;
    private final boolean sharesContext;

    public MatrixClientImpl(URI baseUri, boolean discover, JsonCodec codec, Transport transport,
            MatrixAuthenticationProvider authenticator) {
        this(baseUri, discover, codec, transport, authenticator, false);
    }

    public MatrixClientImpl(URI baseUri, boolean discover, JsonCodec codec, Transport transport,
            MatrixAuthenticationProvider authenticator, boolean ownsTransport) {
        this(MatrixContext.create(baseUri, discover, codec, transport),
                requireNonNull(authenticator, "Authenticator is required"), ownsTransport);
    }

    private MatrixClientImpl(MatrixContext context, MatrixAuthenticationProvider authenticator, boolean ownsTransport) {
        this(context, RequestIdentity.REGULAR,
                authenticator.create(context.baseUri(), context.codec(),
                        new LoginAwareTransport(context.transport(), context.codec(), context.compatibility())),
                ownsTransport, false);
    }

    private MatrixClientImpl(MatrixContext context, RequestIdentity identity, MatrixAuthentication authentication,
            boolean ownsTransport, boolean sharesContext) {
        this(context, identity, authentication, RefreshOnUnauthorizedTransport
                .wrap(IdentityTransport.wrap(context.transport(), identity), authentication, context.codec()),
                ownsTransport, sharesContext);
    }

    private MatrixClientImpl(MatrixContext context, RequestIdentity identity, MatrixAuthentication authentication,
            Transport transport, boolean ownsTransport, boolean sharesContext) {
        this.identity = identity;
        this.sharesContext = sharesContext;
        this.authentication = authentication;
        this.transport = transport;
        this.sharedTransport = context.transport();
        this.ownsTransport = ownsTransport;
        this.baseUri = context.baseUri();
        this.wellknownUri = context.wellknownUri();
        this.codec = context.codec();
        this.eventMapper = context.eventMapper();
        this.compatibility = context.compatibility();
        this.errorHandler = new ErrorHandler(codec);
        this.roomVersions = new RoomVersions(baseUri, transport, codec, authentication, context.roomVersionCache());
    }

    /**
     * Creates the client of an application service for one identity, without any request. The transport stays owned by
     * the application service.
     */
    static MatrixClientImpl applicationServiceClient(MatrixContext context, String asToken, RequestIdentity identity) {
        Transport transport = IdentityTransport.wrap(context.transport(), identity);
        ApplicationServiceAuthentication authentication = new ApplicationServiceAuthentication(asToken,
                identity.isSender() ? () -> whoAmI(context, transport, asToken) : identity::userId);
        return new MatrixClientImpl(context, identity, authentication, transport, false, true);
    }

    /**
     * Logs a user in with the {@code as_token} and returns a regular client with its own access token and its own view
     * of the server versions, on the connection of the application service.
     */
    static MatrixClientImpl applicationServiceLogin(MatrixContext context, String asToken, LoginRequest login) {
        MatrixContext session = context.forNewSession();
        LoginMatrixAuthentication authentication = new LoginMatrixAuthentication(session.baseUri(), session.codec(),
                new LoginAwareTransport(session.transport(), session.codec(), session.compatibility()), login,
                Map.of("Authorization", "Bearer " + asToken));
        authentication.buildAuthenticationHeaders(true);
        return new MatrixClientImpl(session, RequestIdentity.REGULAR, authentication, false, true);
    }

    private static UserId whoAmI(MatrixContext context, Transport transport, String asToken) {
        ApplicationServiceAuthentication authentication = new ApplicationServiceAuthentication(asToken, () -> null);
        return new UserDataManagementImpl(context.baseUri(), transport, context.codec(), authentication).whoAmI()
                .userId();
    }

    public URI baseUri() {
        return baseUri;
    }

    @Override
    public void close() {
        // The clients of an application service share its retries: only closing the application service stops them.
        if (!sharesContext && sharedTransport instanceof RetryingTransport retrying) {
            retrying.stop();
        }
        if (ownsTransport) {
            transport.close();
        }
    }

    @Override
    public EventMapper eventMapper() {
        return eventMapper;
    }

    @Override
    public ServerDiscoveryInformation getServerDiscoveryInformation() {
        URI discoveryUri = UriBuilder.fromBase(wellknownUri).path("/.well-known/matrix/client").build();
        Response response = transport.get(discoveryUri, null);
        if (response.isSuccess()) {
            return codec.deserialize(response.body(), ServerDiscoveryInformation.class);
        }
        return errorHandler.handleNotFound(response, null);
    }

    @Override
    public ServerSupportInformation getServerSupportInformation() {
        URI supportUri = UriBuilder.fromBase(wellknownUri).path("/.well-known/matrix/support").build();
        Response response = transport.get(supportUri, null);
        if (response.isSuccess()) {
            return codec.deserialize(response.body(), ServerSupportInformation.class);
        }
        return errorHandler.handleNotFound(response, null);
    }

    @Override
    public PolicyServerInformation getPolicyServer() {
        URI supportUri = UriBuilder.fromBase(wellknownUri).path("/.well-known/matrix/policy_server").build();
        Response response = transport.get(supportUri, null);
        if (response.isSuccess()) {
            return codec.deserialize(response.body(), PolicyServerInformation.class);
        }
        return errorHandler.handleNotFound(response, null);
    }

    @Override
    public VersionsResponse getVersions() {
        URI versionsUri = UriBuilder.fromBase(baseUri).path("_matrix/client/versions").build();
        Map<String, String> authHeaders = authentication.buildAuthenticationHeaders(false);
        Response response = transport.get(versionsUri, authHeaders);
        if (response.isSuccess()) {
            return codec.deserialize(response.body(), VersionsResponse.class);
        }
        throw errorHandler.handleException(response);
    }

    @Override
    public VersionsResponse serverVersions() {
        return compatibility.versions();
    }

    @Override
    public CapabilitiesResponse getCapabilities() {
        URI capabilityUri = UriBuilder.fromBase(baseUri).path("/_matrix/client/v3/capabilities").build();
        Map<String, String> authHeaders = authentication.buildAuthenticationHeaders(false);
        Response response = transport.get(capabilityUri, authHeaders);
        if (response.isSuccess()) {
            CapabilitiesResponse capabilities = codec.deserialize(response.body(), CapabilitiesResponse.class);
            logUnknownValues(capabilities);
            return capabilities;
        }
        throw errorHandler.handleException(response);
    }

    @Override
    public LoginFlowsResponse getLegacyLogins() {
        URI loginUri = UriBuilder.fromBase(baseUri).path("/_matrix/client/v3/login").build();
        Map<String, String> authHeaders = authentication.buildAuthenticationHeaders(false);
        Response response = transport.get(loginUri, authHeaders);
        if (response.isSuccess()) {
            LoginFlowsResponse logins = codec.deserialize(response.body(), LoginFlowsResponse.class);
            if (logins.flows() != null) {
                logins.flows().forEach(flow -> UnknownValues.loginType(flow.type()));
            }
            return logins;
        } else if (response.isNotFound()) {
            throw new LegacyAuthenticationMatrixException();
        }
        throw errorHandler.handleException(response);
    }

    @Override
    public AuthMetadataResponse getAuthMetadata() {
        URI authmetadataUri = UriBuilder.fromBase(baseUri).path("/_matrix/client/v1/auth_metadata").build();
        Response response = transport.get(authmetadataUri, null);
        if (response.isSuccess()) {
            return codec.deserialize(response.body(), AuthMetadataResponse.class);
        } else if (response.isNotFound()) {
            throw new OAuth2AuthenticationMatrixException();
        }
        throw errorHandler.handleException(response);
    }

    @Override
    public UserManagement userManagement() {
        return new UserManagementImpl(baseUri, transport, codec, authentication, identity.applicationService());
    }

    @Override
    public UserDirectoryManagement userDirectoryManagement() {
        return new UserDirectoryManagementImpl(baseUri, transport, codec, authentication, compatibility,
                identity.applicationService());
    }

    @Override
    public AccountManagement accountManagement() {
        return new AccountManagementImpl(baseUri, transport, codec, authentication, identity.applicationService());
    }

    @Override
    public DeviceManagement deviceManagement() {
        return new DeviceManagementImpl(baseUri, transport, codec, authentication);
    }

    @Override
    public EncryptionManagement encryptionManagement() {
        return new EncryptionManagementImpl(baseUri, transport, codec, authentication);
    }

    @Override
    public MessageSearchManagement messageSearchManagement() {
        return new MessageSearchManagementImpl(baseUri, transport, codec, authentication);
    }

    @Override
    public SpaceManagement spaceManagement() {
        return new SpaceManagementImpl(baseUri, transport, codec, authentication);
    }

    @Override
    public ProfileManagement profileManagement() {
        return new ProfileManagementImpl(baseUri, transport, codec, authentication, compatibility);
    }

    @Override
    public PresenceManagement presenceManagement() {
        return new PresenceManagementImpl(baseUri, transport, codec, authentication);
    }

    @Override
    public PushManagement pushManagement() {
        return new PushManagementImpl(baseUri, transport, codec, authentication);
    }

    @Override
    public ThirdPartyManagement thirdPartyManagement() {
        return new ThirdPartyManagementImpl(baseUri, transport, codec, authentication);
    }

    @Override
    public ServerAdminManagement serverAdminManagement() {
        return new ServerAdminManagementImpl(baseUri, transport, codec, authentication);
    }

    @Override
    public VoipManagement voipManagement() {
        return new VoipManagementImpl(baseUri, transport, codec, authentication);
    }

    @Override
    public MediaManagement mediaManagement() {
        return new MediaManagementImpl(baseUri, transport, codec, authentication, compatibility);
    }

    @Override
    public Synchronizer syncClient() {
        if (identity.isSender()) {
            throw new IllegalStateException("An application service can only sync as a virtual user");
        }
        return new SynchronizerImpl(baseUri, transport, codec, authentication);
    }

    @Override
    public UserDataManagement userDataManagement() {
        return new UserDataManagementImpl(baseUri, transport, codec, authentication);
    }

    @Override
    public RoomManagement createRoom(CreateRoomRequest createRoomRequest) {
        URI createRoomUri = UriBuilder.fromBase(baseUri).path("/_matrix/client/v3/createRoom").build();
        Create creationContent = createRoomRequest.creationContent();
        String roomVersion = createRoomRequest.roomVersion();
        if (hasAdditionalCreators(creationContent)) {
            roomVersions.require(null, roomVersion != null ? roomVersion : roomVersions.serverDefault(),
                    Feature.ADDITIONAL_CREATORS);
        }
        if (creationContent != null && creationContent.additionalCreators() != null) {
            compatibility.checkParameter(ServerFeature.ADDITIONAL_CREATORS, "additional_creators");
        }
        Map<String, String> authHeaders = authentication.buildAuthenticationHeaders(true);
        String body = codec.serialize(createRoomRequest, JsonSerializationMode.CANONICAL_JSON);
        Response response = transport.post(createRoomUri, authHeaders, body);
        if (response.isSuccess()) {
            RoomId roomId = codec.deserialize(response.body(), RoomIdBody.class).roomId();
            roomVersions.remember(roomId, roomVersion);
            return createRoomManagement(roomId);
        }
        throw errorHandler.handleException(response);
    }

    private static boolean hasAdditionalCreators(Create creationContent) {
        if (creationContent == null || creationContent.additionalCreators() == null) {
            return false;
        }
        return !(creationContent.additionalCreators() instanceof Collection<?> creators && creators.isEmpty());
    }

    @Override
    public RoomManagement getRoomById(RoomId roomId) {
        return createRoomManagement(roomId);
    }

    @Override
    public RoomManagement getRoomByAlias(RoomAlias roomAlias) {
        URI aliasUri = UriBuilder.fromBase(baseUri).path("/_matrix/client/v3/directory/room/{roomAlias}", roomAlias)
                .build();
        Map<String, String> authHeaders = authentication.buildAuthenticationHeaders(true);
        Response response = transport.get(aliasUri, authHeaders);
        if (response.isSuccess()) {
            RoomId roomId = codec.deserialize(response.body(), RoomIdBody.class).roomId();
            return createRoomManagement(roomId);
        }
        return errorHandler.handleNotFound(response, null);
    }

    @Override
    public List<RoomManagement> getJoinedRooms() {
        URI joinedRoomUri = UriBuilder.fromBase(baseUri).path("/_matrix/client/v3/joined_rooms").build();
        Map<String, String> authHeaders = authentication.buildAuthenticationHeaders(true);
        Response response = transport.get(joinedRoomUri, authHeaders);
        if (response.isSuccess()) {
            JoinedRoomsResponse roomsResponse = codec.deserialize(response.body(), JoinedRoomsResponse.class);
            return roomsResponse.joinedRooms().stream().map(this::createRoomManagement).toList();
        }
        throw errorHandler.handleException(response);
    }

    @Override
    public PublicRoomsResponse getPublicRooms(int limit, String server, String since) {
        if (limit < 0) {
            throw new IllegalArgumentException("limit must not be negative");
        }
        UriBuilder builder = UriBuilder.fromBase(baseUri).path("/_matrix/client/v3/publicRooms").queryParam("limit",
                limit);
        if (server != null) {
            builder.queryParam("server", server);
        }
        if (since != null) {
            builder.queryParam("since", since);
        }
        Map<String, String> authHeaders = authentication.buildAuthenticationHeaders(true);
        Response response = transport.get(builder.build(), authHeaders);
        if (response.isSuccess()) {
            return codec.deserialize(response.body(), PublicRoomsResponse.class);
        }
        throw errorHandler.handleException(response);
    }

    @Override
    public PublicRoomsResponse findPublicRooms(String server, PublicRoomsRequest publicRoomsRequest) {
        UriBuilder builder = UriBuilder.fromBase(baseUri).path("/_matrix/client/v3/publicRooms");
        if (server != null) {
            builder.queryParam("server", server);
        }
        Map<String, String> authHeaders = authentication.buildAuthenticationHeaders(true);
        String body = codec.serialize(publicRoomsRequest);
        Response response = transport.post(builder.build(), authHeaders, body);
        if (response.isSuccess()) {
            return codec.deserialize(response.body(), PublicRoomsResponse.class);
        }
        throw errorHandler.handleException(response);
    }

    @Override
    public RoomSummaryResponse getRoomSummary(RoomIdOrAlias roomIdOrAlias, List<String> via) {
        UriBuilder builder = UriBuilder.fromBase(baseUri).path("/_matrix/client/v1/room_summary/{roomIdOrAlias}",
                roomIdOrAlias);
        if (via != null) {
            builder.queryParam("via", via);
        }
        Map<String, String> authHeaders = authentication.buildAuthenticationHeaders(true);
        Response response = transport.get(builder.build(), authHeaders);
        if (response.isSuccess()) {
            return codec.deserialize(response.body(), RoomSummaryResponse.class);
        }
        return errorHandler.handleNotFound(response, null);
    }

    @Override
    public RoomManagement joinRoom(RoomIdOrAlias roomIdOrAlias, String reason, ThirdPartySigned thirdPartySigned,
            List<String> via) {
        UriBuilder builder = UriBuilder.fromBase(baseUri).path("/_matrix/client/v3/join/{roomIdOrAlias}",
                roomIdOrAlias);
        addCandidateServers(builder, via);
        Map<String, String> authHeaders = authentication.buildAuthenticationHeaders(true);
        JoinRoomRequest request = new JoinRoomRequest(reason, thirdPartySigned);
        String body = codec.serialize(request);
        Response response = transport.post(builder.build(), authHeaders, body);
        if (response.isSuccess()) {
            RoomId roomId = codec.deserialize(response.body(), RoomIdBody.class).roomId();
            return createRoomManagement(roomId);
        }
        throw errorHandler.handleException(response);
    }

    @Override
    public RoomManagement knockRoom(RoomIdOrAlias roomIdOrAlias, String reason, List<String> via) {
        UriBuilder builder = UriBuilder.fromBase(baseUri).path("/_matrix/client/v3/knock/{roomIdOrAlias}",
                roomIdOrAlias);
        addCandidateServers(builder, via);
        // The version cannot be found from an alias without resolving it, so only room IDs are checked.
        if (roomIdOrAlias.value().startsWith("!")) {
            roomVersions.require(RoomId.of(roomIdOrAlias.value()), Feature.KNOCKING);
        }
        Map<String, String> authHeaders = authentication.buildAuthenticationHeaders(true);
        ReasonBody request = new ReasonBody(reason);
        String body = codec.serialize(request);
        Response response = transport.post(builder.build(), authHeaders, body);
        if (response.isSuccess()) {
            RoomId roomId = codec.deserialize(response.body(), RoomIdBody.class).roomId();
            return createRoomManagement(roomId);
        }
        throw errorHandler.handleException(response);
    }

    @Override
    public void logout() {
        if (authentication instanceof Disconnectable disconnectable) {
            disconnectable.logout();
        } else {
            logout("/_matrix/client/v3/logout");
        }
    }

    @Override
    public void logoutAllDevices() {
        if (authentication instanceof Disconnectable disconnectable) {
            disconnectable.logoutAllDevices();
        } else {
            logout("/_matrix/client/v3/logout/all");
        }
    }

    private void logout(String path) {
        URI logoutUri = UriBuilder.fromBase(baseUri).path(path).build();
        Map<String, String> authHeaders = authentication.buildAuthenticationHeaders(true);
        Response response = transport.post(logoutUri, authHeaders, null);
        if (!response.isSuccess()) {
            throw errorHandler.handleException(response);
        }
    }

    private static void logUnknownValues(CapabilitiesResponse response) {
        CapabilitiesResponse.Capabilities capabilities = response.capabilities();
        if (capabilities == null) {
            return;
        }
        if (capabilities.otherProperties() != null) {
            capabilities.otherProperties().keySet().forEach(name -> UnknownValues.log("capability", name));
        }
        CapabilitiesResponse.Capabilities.RoomVersionsCapability rooms = capabilities.roomVersions();
        if (rooms != null) {
            UnknownValues.roomVersion(rooms.defaultVersion());
            if (rooms.available() != null) {
                rooms.available().keySet().forEach(UnknownValues::roomVersion);
            }
        }
    }

    /**
     * Adds the candidate servers as {@code via}, and as {@code server_name} for servers older than v1.12. The latter
     * was removed in v1.14 and is kept for those servers.
     */
    private static void addCandidateServers(UriBuilder builder, List<String> via) {
        if (via == null || via.isEmpty()) {
            return;
        }
        LOGGER.log(INFO, "Sending server_name, removed in v1.14, alongside via for older servers");
        builder.queryParam("via", via).queryParam("server_name", via);
    }

    private RoomManagement createRoomManagement(RoomId roomId) {
        return new RoomManagementImpl(roomId, new RoomContext(baseUri, transport, codec, authentication, eventMapper,
                compatibility, roomVersions, identity.applicationService()));
    }
}