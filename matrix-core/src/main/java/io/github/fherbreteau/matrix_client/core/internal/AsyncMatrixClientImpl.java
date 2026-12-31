package io.github.fherbreteau.matrix_client.core.internal;

import io.github.fherbreteau.matrix_client.core.MatrixClient;
import io.github.fherbreteau.matrix_client.core.async.AsyncAccountManagement;
import io.github.fherbreteau.matrix_client.core.async.AsyncDeviceManagement;
import io.github.fherbreteau.matrix_client.core.async.AsyncEncryptionManagement;
import io.github.fherbreteau.matrix_client.core.async.AsyncMatrixClient;
import io.github.fherbreteau.matrix_client.core.async.AsyncMediaManagement;
import io.github.fherbreteau.matrix_client.core.async.AsyncMessageSearchManagement;
import io.github.fherbreteau.matrix_client.core.async.AsyncPresenceManagement;
import io.github.fherbreteau.matrix_client.core.async.AsyncProfileManagement;
import io.github.fherbreteau.matrix_client.core.async.AsyncPushManagement;
import io.github.fherbreteau.matrix_client.core.async.AsyncRoomManagement;
import io.github.fherbreteau.matrix_client.core.async.AsyncServerAdminManagement;
import io.github.fherbreteau.matrix_client.core.async.AsyncSpaceManagement;
import io.github.fherbreteau.matrix_client.core.async.AsyncSynchronizer;
import io.github.fherbreteau.matrix_client.core.async.AsyncThirdPartyManagement;
import io.github.fherbreteau.matrix_client.core.async.AsyncUserDataManagement;
import io.github.fherbreteau.matrix_client.core.async.AsyncUserDirectoryManagement;
import io.github.fherbreteau.matrix_client.core.async.AsyncUserManagement;
import io.github.fherbreteau.matrix_client.core.async.AsyncVoipManagement;
import io.github.fherbreteau.matrix_client.core.transport.Transport;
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
import java.util.function.Supplier;

/** Sends the requests of {@link MatrixClientImpl} without blocking. Thread-safe. */
final class AsyncMatrixClientImpl implements AsyncMatrixClient {

    private final MatrixClientImpl delegate;
    private final Transport transport;

    AsyncMatrixClientImpl(MatrixClientImpl delegate, Transport transport) {
        this.delegate = delegate;
        this.transport = transport;
    }

    @Override
    public MatrixClient blocking() {
        return delegate;
    }

    @Override
    public CompletableFuture<ServerDiscoveryInformation> getServerDiscoveryInformation() {
        return ApiCall.async(transport, delegate::getServerDiscoveryInformationCall);
    }

    @Override
    public CompletableFuture<ServerSupportInformation> getServerSupportInformation() {
        return ApiCall.async(transport, delegate::getServerSupportInformationCall);
    }

    @Override
    public CompletableFuture<PolicyServerInformation> getPolicyServer() {
        return ApiCall.async(transport, delegate::getPolicyServerCall);
    }

    @Override
    public CompletableFuture<VersionsResponse> getVersions() {
        return ApiCall.async(transport, delegate::getVersionsCall);
    }

    @Override
    public CompletableFuture<CapabilitiesResponse> getCapabilities() {
        return ApiCall.async(transport, delegate::getCapabilitiesCall);
    }

    @Override
    public CompletableFuture<LoginFlowsResponse> getLegacyLogins() {
        return ApiCall.async(transport, delegate::getLegacyLoginsCall);
    }

    @Override
    public CompletableFuture<AuthMetadataResponse> getAuthMetadata() {
        return ApiCall.async(transport, delegate::getAuthMetadataCall);
    }

    @Override
    public AsyncUserManagement userManagement() {
        return new AsyncUserManagementImpl((UserManagementImpl) delegate.userManagement(), transport);
    }

    @Override
    public AsyncUserDirectoryManagement userDirectoryManagement() {
        return new AsyncUserDirectoryManagementImpl((UserDirectoryManagementImpl) delegate.userDirectoryManagement(),
                transport);
    }

    @Override
    public AsyncUserDataManagement userDataManagement() {
        return new AsyncUserDataManagementImpl((UserDataManagementImpl) delegate.userDataManagement(), transport);
    }

    @Override
    public AsyncAccountManagement accountManagement() {
        return new AsyncAccountManagementImpl((AccountManagementImpl) delegate.accountManagement(), transport);
    }

    @Override
    public AsyncDeviceManagement deviceManagement() {
        return new AsyncDeviceManagementImpl((DeviceManagementImpl) delegate.deviceManagement(), transport);
    }

    @Override
    public AsyncEncryptionManagement encryptionManagement() {
        return new AsyncEncryptionManagementImpl((EncryptionManagementImpl) delegate.encryptionManagement(), transport);
    }

    @Override
    public AsyncMessageSearchManagement messageSearchManagement() {
        return new AsyncMessageSearchManagementImpl((MessageSearchManagementImpl) delegate.messageSearchManagement(),
                transport);
    }

    @Override
    public AsyncSpaceManagement spaceManagement() {
        return new AsyncSpaceManagementImpl((SpaceManagementImpl) delegate.spaceManagement(), transport);
    }

    @Override
    public AsyncProfileManagement profileManagement() {
        return new AsyncProfileManagementImpl((ProfileManagementImpl) delegate.profileManagement(), transport);
    }

    @Override
    public AsyncPresenceManagement presenceManagement() {
        return new AsyncPresenceManagementImpl((PresenceManagementImpl) delegate.presenceManagement(), transport);
    }

    @Override
    public AsyncPushManagement pushManagement() {
        return new AsyncPushManagementImpl((PushManagementImpl) delegate.pushManagement(), transport);
    }

    @Override
    public AsyncThirdPartyManagement thirdPartyManagement() {
        return new AsyncThirdPartyManagementImpl((ThirdPartyManagementImpl) delegate.thirdPartyManagement(), transport);
    }

    @Override
    public AsyncServerAdminManagement serverAdminManagement() {
        return new AsyncServerAdminManagementImpl((ServerAdminManagementImpl) delegate.serverAdminManagement(),
                transport);
    }

    @Override
    public AsyncVoipManagement voipManagement() {
        return new AsyncVoipManagementImpl((VoipManagementImpl) delegate.voipManagement(), transport);
    }

    @Override
    public AsyncMediaManagement mediaManagement() {
        return new AsyncMediaManagementImpl((MediaManagementImpl) delegate.mediaManagement(), transport);
    }

    @Override
    public AsyncSynchronizer syncClient() {
        return new AsyncSynchronizerImpl((SynchronizerImpl) delegate.syncClient(), transport);
    }

    @Override
    public CompletableFuture<AsyncRoomManagement> createRoom(CreateRoomRequest request) {
        return Futures.apply(
                after(() -> delegate.requireForCreationAsync(request), () -> delegate.createRoomCall(request)),
                this::room);
    }

    @Override
    public AsyncRoomManagement getRoomById(RoomId roomId) {
        return new AsyncRoomManagementImpl(delegate.createRoomManagement(roomId), transport);
    }

    @Override
    public CompletableFuture<AsyncRoomManagement> getRoomByAlias(RoomAlias roomAlias) {
        return Futures.apply(ApiCall.async(transport, () -> delegate.getRoomByAliasCall(roomAlias)),
                roomId -> roomId == null ? null : room(roomId));
    }

    @Override
    public CompletableFuture<List<AsyncRoomManagement>> getJoinedRooms() {
        return Futures.apply(ApiCall.async(transport, delegate::getJoinedRoomsCall),
                rooms -> rooms.stream().map(this::room).toList());
    }

    @Override
    public CompletableFuture<PublicRoomsResponse> getPublicRooms(int limit, String server, String since) {
        return ApiCall.async(transport, () -> delegate.getPublicRoomsCall(limit, server, since));
    }

    @Override
    public CompletableFuture<PublicRoomsResponse> findPublicRooms(String server,
            PublicRoomsRequest publicRoomsRequest) {
        return ApiCall.async(transport, () -> delegate.findPublicRoomsCall(server, publicRoomsRequest));
    }

    @Override
    public CompletableFuture<RoomSummaryResponse> getRoomSummary(RoomIdOrAlias roomIdOrAlias, List<String> via) {
        return ApiCall.async(transport, () -> delegate.getRoomSummaryCall(roomIdOrAlias, via));
    }

    @Override
    public CompletableFuture<AsyncRoomManagement> joinRoom(RoomIdOrAlias roomIdOrAlias, String reason,
            ThirdPartySigned thirdPartySigned, List<String> via) {
        return Futures.apply(
                ApiCall.async(transport, () -> delegate.joinRoomCall(roomIdOrAlias, reason, thirdPartySigned, via)),
                this::room);
    }

    @Override
    public CompletableFuture<AsyncRoomManagement> knockRoom(RoomIdOrAlias roomIdOrAlias, String reason,
            List<String> via) {
        return Futures.apply(after(() -> delegate.requireForKnockAsync(roomIdOrAlias),
                () -> delegate.knockRoomCall(roomIdOrAlias, reason, via)), this::room);
    }

    @Override
    public CompletableFuture<Void> logout() {
        return delegate.logoutAsync();
    }

    @Override
    public CompletableFuture<Void> logoutAllDevices() {
        return delegate.logoutAllDevicesAsync();
    }

    private AsyncRoomManagement room(RoomId roomId) {
        return new AsyncRoomManagementImpl(delegate.createRoomManagement(roomId), transport);
    }

    /** Sends the call once the check succeeded; the failures of both complete the future. */
    private <T> CompletableFuture<T> after(Supplier<CompletableFuture<Void>> check, Supplier<ApiCall<T>> call) {
        return Futures
                .unwrap(Futures.compose(Futures.compose(CompletableFuture.completedFuture(null), start -> check.get()),
                        checked -> ApiCall.async(transport, call)));
    }
}
