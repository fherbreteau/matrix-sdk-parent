package io.github.fherbreteau.matrix_client.core.async;

import io.github.fherbreteau.matrix_client.core.MatrixClient;
import io.github.fherbreteau.matrix_client.core.exception.MatrixException;
import io.github.fherbreteau.matrix_client.core.exception.RoomUpgradeRequiredMatrixException;
import io.github.fherbreteau.matrix_client.model.RoomAlias;
import io.github.fherbreteau.matrix_client.model.RoomId;
import io.github.fherbreteau.matrix_client.model.RoomIdOrAlias;
import io.github.fherbreteau.matrix_client.model.auth.AuthMetadataResponse;
import io.github.fherbreteau.matrix_client.model.auth.LoginFlowsResponse;
import io.github.fherbreteau.matrix_client.model.capabilities.CapabilitiesResponse;
import io.github.fherbreteau.matrix_client.model.discovery.PolicyServerInformation;
import io.github.fherbreteau.matrix_client.model.discovery.ServerDiscoveryInformation;
import io.github.fherbreteau.matrix_client.model.discovery.ServerSupportInformation;
import io.github.fherbreteau.matrix_client.model.discovery.VersionsResponse;
import io.github.fherbreteau.matrix_client.model.room.CreateRoomRequest;
import io.github.fherbreteau.matrix_client.model.room.RoomSummaryResponse;
import io.github.fherbreteau.matrix_client.model.room.directory.PublicRoomsRequest;
import io.github.fherbreteau.matrix_client.model.room.directory.PublicRoomsResponse;
import io.github.fherbreteau.matrix_client.model.room.membership.ThirdPartySigned;
import java.util.List;
import java.util.concurrent.CompletableFuture;

/**
 * Asynchronous view of {@link MatrixClient}. Every operation returns without waiting for the network and gives the
 * result of the blocking form. The exceptions documented as thrown complete the returned future instead, and cancelling
 * a future cancels the request in flight.
 */
public interface AsyncMatrixClient {

    /**
     * Returns the blocking view of this client, which also gives what needs no asynchronous variant.
     *
     * @return the blocking client
     */
    MatrixClient blocking();

    /**
     * Retrieves the homeserver's Matrix client discovery information, or {@code null} when the well-known resource is
     * not found.
     *
     * @return a future completed with the discovery information, or {@code null} when unavailable
     * @throws MatrixException if the request fails or its response cannot be decoded
     * @spec https://spec.matrix.org/v1.19/client-server-api/#getwell-knownmatrixclient GET /.well-known/matrix/client
     */
    CompletableFuture<ServerDiscoveryInformation> getServerDiscoveryInformation();

    /**
     * Retrieves optional homeserver support information, or {@code null} when the well-known resource is not found.
     *
     * @return a future completed with the support information, or {@code null} when unavailable
     * @throws MatrixException if the request fails or its response cannot be decoded
     * @spec https://spec.matrix.org/v1.19/client-server-api/#getwell-knownmatrixsupport GET /.well-known/matrix/support
     */
    CompletableFuture<ServerSupportInformation> getServerSupportInformation();

    /**
     * Retrieves optional policy-server discovery information, or {@code null} when the well-known resource is not
     * found.
     *
     * @return a future completed with the policy-server information, or {@code null} when unavailable
     * @throws MatrixException if the request fails or its response cannot be decoded
     * @spec https://spec.matrix.org/v1.19/client-server-api/#getwell-knownmatrixpolicy_server GET
     *       /.well-known/matrix/policy_server
     */
    CompletableFuture<PolicyServerInformation> getPolicyServer();

    /**
     * Retrieves the Client-Server API versions supported by the homeserver.
     *
     * @return a future completed with the supported versions and unstable feature identifiers
     * @throws MatrixException if the request fails or its response cannot be decoded
     * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientversions GET /_matrix/client/versions
     */
    CompletableFuture<VersionsResponse> getVersions();

    /**
     * Retrieves the homeserver's advertised capabilities for the authenticated user.
     *
     * @return a future completed with the advertised capabilities
     * @throws MatrixException if the request fails or its response cannot be decoded
     * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv3capabilities GET
     *       /_matrix/client/v3/capabilities
     */
    CompletableFuture<CapabilitiesResponse> getCapabilities();

    /**
     * Retrieves the legacy login flows advertised by the homeserver.
     *
     * @return a future completed with the available login flows
     * @throws MatrixException if the request fails; a missing endpoint is reported as a legacy-authentication error
     * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv3login GET /_matrix/client/v3/login
     */
    CompletableFuture<LoginFlowsResponse> getLegacyLogins();

    /**
     * Retrieves homeserver authentication metadata.
     *
     * @return a future completed with the authentication metadata
     * @throws MatrixException if the request fails; a missing endpoint is reported as an OAuth-authentication error
     * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv1auth_metadata GET
     *       /_matrix/client/v1/auth_metadata
     */
    CompletableFuture<AuthMetadataResponse> getAuthMetadata();

    /**
     * Provides user registration and account operations.
     *
     * @return user-management operations
     */
    AsyncUserManagement userManagement();

    /**
     * Provides user-directory operations.
     *
     * @return user-directory operations
     */
    AsyncUserDirectoryManagement userDirectoryManagement();

    /**
     * Provides account-data and account-information operations.
     *
     * @return user-data operations
     */
    AsyncUserDataManagement userDataManagement();

    /**
     * Provides account-management operations.
     *
     * @return account-management operations
     */
    AsyncAccountManagement accountManagement();

    /**
     * Provides device-management operations.
     *
     * @return device-management operations
     */
    AsyncDeviceManagement deviceManagement();

    /**
     * Provides end-to-end encryption operations.
     *
     * @return encryption operations
     */
    AsyncEncryptionManagement encryptionManagement();

    /**
     * Provides server-side message-search operations.
     *
     * @return message-search operations
     */
    AsyncMessageSearchManagement messageSearchManagement();

    /**
     * Provides space-management operations.
     *
     * @return space-management operations
     */
    AsyncSpaceManagement spaceManagement();

    /**
     * Provides profile operations.
     *
     * @return profile operations
     */
    AsyncProfileManagement profileManagement();

    /**
     * Provides presence operations.
     *
     * @return presence operations
     */
    AsyncPresenceManagement presenceManagement();

    /**
     * Provides push-rule operations.
     *
     * @return push operations
     */
    AsyncPushManagement pushManagement();

    /**
     * Provides third-party lookup operations.
     *
     * @return third-party operations
     */
    AsyncThirdPartyManagement thirdPartyManagement();

    /**
     * Provides homeserver administration operations.
     *
     * @return server-administration operations
     */
    AsyncServerAdminManagement serverAdminManagement();

    /**
     * Provides voice-over-IP operations.
     *
     * @return VoIP operations
     */
    AsyncVoipManagement voipManagement();

    /**
     * Provides media repository operations.
     *
     * @return media operations
     */
    AsyncMediaManagement mediaManagement();

    /**
     * Provides sync and filter operations.
     *
     * @return the synchronizer
     * @throws IllegalStateException if the client is the sender client of an application service, which cannot sync
     */
    AsyncSynchronizer syncClient();

    /**
     * Creates a room with the supplied creation parameters.
     *
     * @param request room creation parameters, including {@code additional_creators} when supported by the target room
     *                    version; that field was added in Matrix v1.16
     * @return a future completed with a management handle for the created room
     * @throws RoomUpgradeRequiredMatrixException if {@code additional_creators} is requested for a room version known
     *                                                not to support it
     * @throws MatrixException                    if the homeserver rejects the request or the response cannot be
     *                                                decoded
     * @throws NullPointerException               if {@code request} is {@code null}
     * @spec https://spec.matrix.org/v1.19/client-server-api/#post_matrixclientv3createroom POST
     *       /_matrix/client/v3/createRoom
     */
    CompletableFuture<AsyncRoomManagement> createRoom(CreateRoomRequest request);

    /**
     * Creates a management handle for a known room identifier without making a homeserver request.
     *
     * @param roomId identifier of the room to manage
     * @return a management handle for the room
     */
    AsyncRoomManagement getRoomById(RoomId roomId);

    /**
     * Resolves a room alias and creates a management handle, or returns {@code null} when the alias is unknown.
     *
     * @param roomAlias alias to resolve
     * @return a future completed with a management handle, or {@code null} when the alias does not resolve
     * @throws MatrixException if the request fails or its response cannot be decoded
     * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv3directoryroomroomalias GET
     *       /_matrix/client/v3/directory/room/{roomAlias}
     */
    CompletableFuture<AsyncRoomManagement> getRoomByAlias(RoomAlias roomAlias);

    /**
     * Lists the rooms in which the authenticated user is joined.
     *
     * @return a future completed with handles for joined rooms
     * @throws MatrixException if the request fails or its response cannot be decoded
     * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv3joined_rooms GET
     *       /_matrix/client/v3/joined_rooms
     */
    CompletableFuture<List<AsyncRoomManagement>> getJoinedRooms();

    /**
     * Lists public rooms, optionally continuing from a pagination token.
     *
     * @param limit  maximum number of rooms to return; must not be negative
     * @param server server to query, or {@code null} to use this client's homeserver
     * @param since  pagination token, or {@code null} to start a listing
     * @return a future completed with the public-room page
     * @throws IllegalArgumentException if {@code limit} is negative
     * @throws MatrixException          if the request fails or its response cannot be decoded
     * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv3publicrooms GET
     *       /_matrix/client/v3/publicRooms
     */
    CompletableFuture<PublicRoomsResponse> getPublicRooms(int limit, String server, String since);

    /**
     * Searches the public-room directory using the supplied filters.
     *
     * @param server             server to query, or {@code null} to use this client's homeserver
     * @param publicRoomsRequest search criteria and pagination options
     * @return a future completed with the matching public-room page
     * @throws MatrixException      if the request fails or its response cannot be decoded
     * @throws NullPointerException if {@code publicRoomsRequest} is {@code null}
     * @spec https://spec.matrix.org/v1.19/client-server-api/#post_matrixclientv3publicrooms POST
     *       /_matrix/client/v3/publicRooms
     */
    CompletableFuture<PublicRoomsResponse> findPublicRooms(String server, PublicRoomsRequest publicRoomsRequest);

    /**
     * Retrieves a room summary by identifier or alias, or {@code null} if it is unavailable.
     *
     * @param roomIdOrAlias room identifier or alias to summarize
     * @param via           candidate servers used to locate the room, or {@code null} when none are supplied
     * @return a future completed with the summary, or {@code null} when the room is not found
     * @throws MatrixException if the request fails or its response cannot be decoded
     * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv1room_summaryroomidoralias GET
     *       /_matrix/client/v1/room_summary/{roomIdOrAlias}
     * @matrix.added v1.15
     */
    CompletableFuture<RoomSummaryResponse> getRoomSummary(RoomIdOrAlias roomIdOrAlias, List<String> via);

    /**
     * Joins a room by its identifier or alias.
     * <p>
     * The candidate servers are sent as {@code via}, added in v1.12, and as {@code server_name}, removed in v1.14, for
     * older servers. This applies to every join and knock.
     *
     * @param roomIdOrAlias room identifier or alias to join
     * @param via           candidate servers to try when joining, or {@code null} when none are supplied
     * @return a future completed with a management handle for the joined room
     * @throws MatrixException if the homeserver rejects the request or the response cannot be decoded
     * @spec https://spec.matrix.org/v1.19/client-server-api/#post_matrixclientv3joinroomidoralias POST
     *       /_matrix/client/v3/join/{roomIdOrAlias}
     */
    default CompletableFuture<AsyncRoomManagement> joinRoom(RoomIdOrAlias roomIdOrAlias, List<String> via) {
        return joinRoom(roomIdOrAlias, (String) null, via);
    }

    /**
     * Joins a room by its identifier or alias, optionally providing a reason.
     *
     * @param roomIdOrAlias room identifier or alias to join
     * @param reason        optional reason for joining
     * @param via           candidate servers to try when joining, or {@code null} when none are supplied
     * @return a future completed with a management handle for the joined room
     * @throws MatrixException if the homeserver rejects the request or the response cannot be decoded
     * @spec https://spec.matrix.org/v1.19/client-server-api/#post_matrixclientv3joinroomidoralias POST
     *       /_matrix/client/v3/join/{roomIdOrAlias}
     */
    default CompletableFuture<AsyncRoomManagement> joinRoom(RoomIdOrAlias roomIdOrAlias, String reason,
            List<String> via) {
        return joinRoom(roomIdOrAlias, reason, null, via);
    }

    /**
     * Joins a room using third-party invite credentials.
     *
     * @param roomIdOrAlias    room identifier or alias to join
     * @param thirdPartySigned signed third-party invite data
     * @param via              candidate servers to try when joining, or {@code null} when none are supplied
     * @return a future completed with a management handle for the joined room
     * @throws MatrixException if the homeserver rejects the request or the response cannot be decoded
     * @spec https://spec.matrix.org/v1.19/client-server-api/#post_matrixclientv3joinroomidoralias POST
     *       /_matrix/client/v3/join/{roomIdOrAlias}
     */
    default CompletableFuture<AsyncRoomManagement> joinRoom(RoomIdOrAlias roomIdOrAlias,
            ThirdPartySigned thirdPartySigned, List<String> via) {
        return joinRoom(roomIdOrAlias, null, thirdPartySigned, via);
    }

    /**
     * Joins a room by its identifier or alias with optional reason and third-party invite credentials.
     *
     * @param roomIdOrAlias    room identifier or alias to join
     * @param reason           optional reason for joining
     * @param thirdPartySigned optional signed third-party invite data
     * @param via              candidate servers to try when joining, or {@code null} when none are supplied
     * @return a future completed with a management handle for the joined room
     * @throws MatrixException if the homeserver rejects the request or the response cannot be decoded
     * @spec https://spec.matrix.org/v1.19/client-server-api/#post_matrixclientv3joinroomidoralias POST
     *       /_matrix/client/v3/join/{roomIdOrAlias}
     */
    CompletableFuture<AsyncRoomManagement> joinRoom(RoomIdOrAlias roomIdOrAlias, String reason,
            ThirdPartySigned thirdPartySigned, List<String> via);

    /**
     * Knocks on a room by its identifier or alias.
     *
     * @param roomIdOrAlias room identifier or alias to knock on
     * @param via           candidate servers to try when knocking, or {@code null} when none are supplied
     * @return a future completed with a management handle for the room
     * @throws MatrixException if the homeserver rejects the request or the response cannot be decoded
     * @spec https://spec.matrix.org/v1.19/client-server-api/#post_matrixclientv3knockroomidoralias POST
     *       /_matrix/client/v3/knock/{roomIdOrAlias}
     */
    default CompletableFuture<AsyncRoomManagement> knockRoom(RoomIdOrAlias roomIdOrAlias, List<String> via) {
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
     * @return a future completed with a management handle for the room
     * @throws RoomUpgradeRequiredMatrixException if the room version is known not to support knocking
     * @throws MatrixException                    if the homeserver rejects the request or the response cannot be
     *                                                decoded
     * @spec https://spec.matrix.org/v1.19/client-server-api/#post_matrixclientv3knockroomidoralias POST
     *       /_matrix/client/v3/knock/{roomIdOrAlias}
     * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv3roomsroomidstateeventtypestatekey GET
     *       /_matrix/client/v3/rooms/{roomId}/state/{eventType}/{stateKey}
     */
    CompletableFuture<AsyncRoomManagement> knockRoom(RoomIdOrAlias roomIdOrAlias, String reason, List<String> via);

    /**
     * Ends the current authenticated session on this homeserver.
     *
     * @return a future completed once the operation is done
     * @throws MatrixException if the homeserver rejects the request
     * @spec https://spec.matrix.org/v1.19/client-server-api/#post_matrixclientv3logout POST /_matrix/client/v3/logout
     */
    CompletableFuture<Void> logout();

    /**
     * Ends all authenticated sessions on this homeserver.
     *
     * @return a future completed once the operation is done
     * @throws MatrixException if the homeserver rejects the request
     * @spec https://spec.matrix.org/v1.19/client-server-api/#post_matrixclientv3logoutall POST
     *       /_matrix/client/v3/logout/all
     */
    CompletableFuture<Void> logoutAllDevices();
}
