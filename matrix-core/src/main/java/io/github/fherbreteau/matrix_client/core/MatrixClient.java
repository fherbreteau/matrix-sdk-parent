package io.github.fherbreteau.matrix_client.core;

import io.github.fherbreteau.matrix_client.core.async.AsyncMatrixClient;
import java.net.URI;
import java.util.List;

import io.github.fherbreteau.matrix_client.core.exception.MatrixException;
import io.github.fherbreteau.matrix_client.core.exception.RoomUpgradeRequiredMatrixException;
import io.github.fherbreteau.matrix_client.model.events.EventMapper;
import io.github.fherbreteau.matrix_client.model.discovery.VersionsResponse;
import io.github.fherbreteau.matrix_client.model.capabilities.CapabilitiesResponse;
import io.github.fherbreteau.matrix_client.model.room.CreateRoomRequest;
import io.github.fherbreteau.matrix_client.model.room.RoomSummaryResponse;
import io.github.fherbreteau.matrix_client.model.room.directory.PublicRoomsRequest;
import io.github.fherbreteau.matrix_client.model.room.directory.PublicRoomsResponse;
import io.github.fherbreteau.matrix_client.model.RoomAlias;
import io.github.fherbreteau.matrix_client.model.RoomId;
import io.github.fherbreteau.matrix_client.model.RoomIdOrAlias;
import io.github.fherbreteau.matrix_client.model.room.membership.ThirdPartySigned;
import io.github.fherbreteau.matrix_client.model.auth.AuthMetadataResponse;
import io.github.fherbreteau.matrix_client.model.auth.LoginFlowsResponse;
import io.github.fherbreteau.matrix_client.model.discovery.PolicyServerInformation;
import io.github.fherbreteau.matrix_client.model.discovery.ServerDiscoveryInformation;
import io.github.fherbreteau.matrix_client.model.discovery.ServerSupportInformation;

/**
 * Entry point for interacting with a Matrix homeserver.
 * <p>
 * The management-accessor methods are SDK abstractions and have no direct Matrix specification references; methods that
 * perform requests document their corresponding endpoints. Endpoint authentication and rate-limiting requirements are
 * specified by those references. Homeserver error responses are reported as {@link MatrixException}, including the
 * appropriate response exception for {@code M_LIMIT_EXCEEDED}, {@code M_FORBIDDEN}, {@code M_NOT_FOUND},
 * {@code M_UNKNOWN_TOKEN}, {@code M_MISSING_TOKEN}, and corresponding HTTP status codes.
 */
public interface MatrixClient extends AutoCloseable {

    /**
     * Returns the asynchronous view, whose operations return without waiting for the network. It shares the connection,
     * the authentication and the lifecycle of this instance.
     *
     * @return the asynchronous view
     * @throws UnsupportedOperationException if this implementation does not provide one
     */
    default AsyncMatrixClient async() {
        throw new UnsupportedOperationException("The asynchronous view is not provided by this implementation");
    }

    /**
     * Returns the address of the web page on which a user can complete a stage of a User-Interactive Authentication in
     * a browser. No request is sent. {@link InteractiveAuthentication#fallbackUri(String)} uses the session of a flow.
     *
     * @param authType the authentication type of the stage
     * @param session  the session given by the homeserver
     * @return the fallback address on the homeserver
     * @throws NullPointerException          if an argument is {@code null}
     * @throws UnsupportedOperationException if this implementation does not provide it
     * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv3authauthtypefallbackweb GET
     *       /_matrix/client/v3/auth/{authType}/fallback/web
     */
    default URI authenticationFallbackUri(String authType, String session) {
        throw new UnsupportedOperationException("The fallback address is not provided by this implementation");
    }

    /**
     * Retrieves the homeserver's Matrix client discovery information, or {@code null} when the well-known resource is
     * not found.
     *
     * @return the discovery information, or {@code null} when unavailable
     * @throws MatrixException if the request fails or its response cannot be decoded
     * @spec https://spec.matrix.org/v1.19/client-server-api/#getwell-knownmatrixclient GET /.well-known/matrix/client
     */
    ServerDiscoveryInformation getServerDiscoveryInformation();

    /**
     * Retrieves optional homeserver support information, or {@code null} when the well-known resource is not found.
     *
     * @return the support information, or {@code null} when unavailable
     * @throws MatrixException if the request fails or its response cannot be decoded
     * @spec https://spec.matrix.org/v1.19/client-server-api/#getwell-knownmatrixsupport GET /.well-known/matrix/support
     */
    ServerSupportInformation getServerSupportInformation();

    /**
     * Retrieves optional policy-server discovery information, or {@code null} when the well-known resource is not
     * found.
     *
     * @return the policy-server information, or {@code null} when unavailable
     * @throws MatrixException if the request fails or its response cannot be decoded
     * @spec https://spec.matrix.org/v1.19/client-server-api/#getwell-knownmatrixpolicy_server GET
     *       /.well-known/matrix/policy_server
     */
    PolicyServerInformation getPolicyServer();

    /**
     * Retrieves the Client-Server API versions supported by the homeserver.
     *
     * @return the supported versions and unstable feature identifiers
     * @throws MatrixException if the request fails or its response cannot be decoded
     * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientversions GET /_matrix/client/versions
     */
    VersionsResponse getVersions();

    /**
     * Returns the versions and unstable features the homeserver advertised to this client. No request is sent, except
     * on first need for a virtual user of an application service.
     * <p>
     * They are read when the client is built, without authentication, and again, authenticated, after each successful
     * login, but not after a token refresh. {@link #getVersions()} asks the homeserver again without changing them.
     * <p>
     * A client acting as a virtual user of an application service is the exception: its versions are read with the
     * identity of that user on first need, so this method may then send a request and block. A failure to read them is
     * logged and returns those of the application service.
     *
     * @return the last versions read
     * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientversions GET /_matrix/client/versions
     */
    VersionsResponse serverVersions();

    /**
     * Retrieves the homeserver's advertised capabilities for the authenticated user.
     *
     * @return the advertised capabilities
     * @throws MatrixException if the request fails or its response cannot be decoded
     * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv3capabilities GET
     *       /_matrix/client/v3/capabilities
     */
    CapabilitiesResponse getCapabilities();

    /**
     * Retrieves the legacy login flows advertised by the homeserver.
     *
     * @return the available login flows
     * @throws MatrixException if the request fails; a missing endpoint is reported as a legacy-authentication error
     * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv3login GET /_matrix/client/v3/login
     */
    LoginFlowsResponse getLegacyLogins();

    /**
     * Retrieves homeserver authentication metadata.
     *
     * @return the authentication metadata
     * @throws MatrixException if the request fails; a missing endpoint is reported as an OAuth-authentication error
     * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv1auth_metadata GET
     *       /_matrix/client/v1/auth_metadata
     */
    AuthMetadataResponse getAuthMetadata();

    /**
     * Provides access to the event-content mapper configured for this client.
     *
     * @return the mapper used to convert event content to typed model values
     */
    EventMapper eventMapper();

    /**
     * Provides user registration and account operations.
     *
     * @return user-management operations
     */
    UserManagement userManagement();

    /**
     * Provides user-directory operations.
     *
     * @return user-directory operations
     */
    UserDirectoryManagement userDirectoryManagement();

    /**
     * Provides account-data and account-information operations.
     *
     * @return user-data operations
     */
    UserDataManagement userDataManagement();

    /**
     * Provides account-management operations.
     *
     * @return account-management operations
     */
    AccountManagement accountManagement();

    /**
     * Provides device-management operations.
     *
     * @return device-management operations
     */
    DeviceManagement deviceManagement();

    /**
     * Provides end-to-end encryption operations.
     *
     * @return encryption operations
     */
    EncryptionManagement encryptionManagement();

    /**
     * Provides server-side message-search operations.
     *
     * @return message-search operations
     */
    MessageSearchManagement messageSearchManagement();

    /**
     * Provides space-management operations.
     *
     * @return space-management operations
     */
    SpaceManagement spaceManagement();

    /**
     * Provides profile operations.
     *
     * @return profile operations
     */
    ProfileManagement profileManagement();

    /**
     * Provides presence operations.
     *
     * @return presence operations
     */
    PresenceManagement presenceManagement();

    /**
     * Provides push-rule operations.
     *
     * @return push operations
     */
    PushManagement pushManagement();

    /**
     * Provides third-party lookup operations.
     *
     * @return third-party operations
     */
    ThirdPartyManagement thirdPartyManagement();

    /**
     * Provides homeserver administration operations.
     *
     * @return server-administration operations
     */
    ServerAdminManagement serverAdminManagement();

    /**
     * Provides voice-over-IP operations.
     *
     * @return VoIP operations
     */
    VoipManagement voipManagement();

    /**
     * Provides media repository operations.
     *
     * @return media operations
     */
    MediaManagement mediaManagement();

    /**
     * Provides sync and filter operations.
     *
     * @return the synchronizer
     * @throws IllegalStateException if the client is the sender client of an application service, which cannot sync
     */
    Synchronizer syncClient();

    /**
     * Creates a room with the supplied creation parameters.
     *
     * @param request room creation parameters, including {@code additional_creators} when supported by the target room
     *                    version; that field was added in Matrix v1.16
     * @return a management handle for the created room
     * @throws RoomUpgradeRequiredMatrixException if {@code additional_creators} is requested for a room version known
     *                                                not to support it
     * @throws MatrixException                    if the homeserver rejects the request or the response cannot be
     *                                                decoded
     * @throws NullPointerException               if {@code request} is {@code null}
     * @spec https://spec.matrix.org/v1.19/client-server-api/#post_matrixclientv3createroom POST
     *       /_matrix/client/v3/createRoom
     */
    RoomManagement createRoom(CreateRoomRequest request);

    /**
     * Creates a management handle for a known room identifier without making a homeserver request.
     *
     * @param roomId identifier of the room to manage
     * @return a management handle for the room
     */
    RoomManagement getRoomById(RoomId roomId);

    /**
     * Resolves a room alias and creates a management handle, or returns {@code null} when the alias is unknown.
     *
     * @param roomAlias alias to resolve
     * @return a management handle, or {@code null} when the alias does not resolve
     * @throws MatrixException if the request fails or its response cannot be decoded
     * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv3directoryroomroomalias GET
     *       /_matrix/client/v3/directory/room/{roomAlias}
     */
    RoomManagement getRoomByAlias(RoomAlias roomAlias);

    /**
     * Lists the rooms in which the authenticated user is joined.
     *
     * @return handles for joined rooms
     * @throws MatrixException if the request fails or its response cannot be decoded
     * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv3joined_rooms GET
     *       /_matrix/client/v3/joined_rooms
     */
    List<RoomManagement> getJoinedRooms();

    /**
     * Lists public rooms, optionally continuing from a pagination token.
     *
     * @param limit  maximum number of rooms to return; must not be negative
     * @param server server to query, or {@code null} to use this client's homeserver
     * @param since  pagination token, or {@code null} to start a listing
     * @return the public-room page
     * @throws IllegalArgumentException if {@code limit} is negative
     * @throws MatrixException          if the request fails or its response cannot be decoded
     * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv3publicrooms GET
     *       /_matrix/client/v3/publicRooms
     */
    PublicRoomsResponse getPublicRooms(int limit, String server, String since);

    /**
     * Searches the public-room directory using the supplied filters.
     *
     * @param server             server to query, or {@code null} to use this client's homeserver
     * @param publicRoomsRequest search criteria and pagination options
     * @return the matching public-room page
     * @throws MatrixException      if the request fails or its response cannot be decoded
     * @throws NullPointerException if {@code publicRoomsRequest} is {@code null}
     * @spec https://spec.matrix.org/v1.19/client-server-api/#post_matrixclientv3publicrooms POST
     *       /_matrix/client/v3/publicRooms
     */
    PublicRoomsResponse findPublicRooms(String server, PublicRoomsRequest publicRoomsRequest);

    /**
     * Retrieves a room summary by identifier or alias, or {@code null} if it is unavailable.
     *
     * @param roomIdOrAlias room identifier or alias to summarize
     * @param via           candidate servers used to locate the room, or {@code null} when none are supplied
     * @return the summary, or {@code null} when the room is not found
     * @throws MatrixException if the request fails or its response cannot be decoded
     * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv1room_summaryroomidoralias GET
     *       /_matrix/client/v1/room_summary/{roomIdOrAlias}
     * @matrix.added v1.15
     */
    RoomSummaryResponse getRoomSummary(RoomIdOrAlias roomIdOrAlias, List<String> via);

    /**
     * Joins a room by its identifier or alias.
     * <p>
     * The candidate servers are sent as {@code via}, added in v1.12, and as {@code server_name}, removed in v1.14, for
     * older servers. This applies to every join and knock.
     *
     * @param roomIdOrAlias room identifier or alias to join
     * @param via           candidate servers to try when joining, or {@code null} when none are supplied
     * @return a management handle for the joined room
     * @throws MatrixException if the homeserver rejects the request or the response cannot be decoded
     * @spec https://spec.matrix.org/v1.19/client-server-api/#post_matrixclientv3joinroomidoralias POST
     *       /_matrix/client/v3/join/{roomIdOrAlias}
     */
    default RoomManagement joinRoom(RoomIdOrAlias roomIdOrAlias, List<String> via) {
        return joinRoom(roomIdOrAlias, (String) null, via);
    }

    /**
     * Joins a room by its identifier or alias, optionally providing a reason.
     *
     * @param roomIdOrAlias room identifier or alias to join
     * @param reason        optional reason for joining
     * @param via           candidate servers to try when joining, or {@code null} when none are supplied
     * @return a management handle for the joined room
     * @throws MatrixException if the homeserver rejects the request or the response cannot be decoded
     * @spec https://spec.matrix.org/v1.19/client-server-api/#post_matrixclientv3joinroomidoralias POST
     *       /_matrix/client/v3/join/{roomIdOrAlias}
     */
    default RoomManagement joinRoom(RoomIdOrAlias roomIdOrAlias, String reason, List<String> via) {
        return joinRoom(roomIdOrAlias, reason, null, via);
    }

    /**
     * Joins a room using third-party invite credentials.
     *
     * @param roomIdOrAlias    room identifier or alias to join
     * @param thirdPartySigned signed third-party invite data
     * @param via              candidate servers to try when joining, or {@code null} when none are supplied
     * @return a management handle for the joined room
     * @throws MatrixException if the homeserver rejects the request or the response cannot be decoded
     * @spec https://spec.matrix.org/v1.19/client-server-api/#post_matrixclientv3joinroomidoralias POST
     *       /_matrix/client/v3/join/{roomIdOrAlias}
     */
    default RoomManagement joinRoom(RoomIdOrAlias roomIdOrAlias, ThirdPartySigned thirdPartySigned, List<String> via) {
        return joinRoom(roomIdOrAlias, null, thirdPartySigned, via);
    }

    /**
     * Joins a room by its identifier or alias with optional reason and third-party invite credentials.
     *
     * @param roomIdOrAlias    room identifier or alias to join
     * @param reason           optional reason for joining
     * @param thirdPartySigned optional signed third-party invite data
     * @param via              candidate servers to try when joining, or {@code null} when none are supplied
     * @return a management handle for the joined room
     * @throws MatrixException if the homeserver rejects the request or the response cannot be decoded
     * @spec https://spec.matrix.org/v1.19/client-server-api/#post_matrixclientv3joinroomidoralias POST
     *       /_matrix/client/v3/join/{roomIdOrAlias}
     */
    RoomManagement joinRoom(RoomIdOrAlias roomIdOrAlias, String reason, ThirdPartySigned thirdPartySigned,
            List<String> via);

    /**
     * Knocks on a room by its identifier or alias.
     *
     * @param roomIdOrAlias room identifier or alias to knock on
     * @param via           candidate servers to try when knocking, or {@code null} when none are supplied
     * @return a management handle for the room
     * @throws MatrixException if the homeserver rejects the request or the response cannot be decoded
     * @spec https://spec.matrix.org/v1.19/client-server-api/#post_matrixclientv3knockroomidoralias POST
     *       /_matrix/client/v3/knock/{roomIdOrAlias}
     */
    default RoomManagement knockRoom(RoomIdOrAlias roomIdOrAlias, List<String> via) {
        return knockRoom(roomIdOrAlias, (String) null, via);
    }

    /**
     * Knocks on a room by its identifier or alias, optionally providing a reason.
     * <p>
     * For a room ID, the room version is read from {@code m.room.create} (GET
     * {@code /rooms/{roomId}/state/m.room.create}) and cached. It is usually not readable before joining; the knock is
     * then sent. An alias is not checked.
     *
     * @param roomIdOrAlias room identifier or alias to knock on
     * @param reason        optional reason for knocking
     * @param via           candidate servers to try when knocking, or {@code null} when none are supplied
     * @return a management handle for the room
     * @throws RoomUpgradeRequiredMatrixException if the room version is known not to support knocking
     * @throws MatrixException                    if the homeserver rejects the request or the response cannot be
     *                                                decoded
     * @spec https://spec.matrix.org/v1.19/client-server-api/#post_matrixclientv3knockroomidoralias POST
     *       /_matrix/client/v3/knock/{roomIdOrAlias}
     * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv3roomsroomidstateeventtypestatekey GET
     *       /_matrix/client/v3/rooms/{roomId}/state/{eventType}/{stateKey}
     */
    RoomManagement knockRoom(RoomIdOrAlias roomIdOrAlias, String reason, List<String> via);

    /**
     * Ends the current authenticated session on this homeserver.
     *
     * @throws MatrixException if the homeserver rejects the request
     * @spec https://spec.matrix.org/v1.19/client-server-api/#post_matrixclientv3logout POST /_matrix/client/v3/logout
     */
    void logout();

    /**
     * Ends all authenticated sessions on this homeserver.
     *
     * @throws MatrixException if the homeserver rejects the request
     * @spec https://spec.matrix.org/v1.19/client-server-api/#post_matrixclientv3logoutall POST
     *       /_matrix/client/v3/logout/all
     */
    void logoutAllDevices();
}
