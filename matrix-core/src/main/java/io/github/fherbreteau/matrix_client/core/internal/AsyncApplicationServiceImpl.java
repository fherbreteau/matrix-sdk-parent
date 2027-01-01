package io.github.fherbreteau.matrix_client.core.internal;

import io.github.fherbreteau.matrix_client.core.async.AsyncApplicationService;
import io.github.fherbreteau.matrix_client.core.async.AsyncMatrixClient;
import io.github.fherbreteau.matrix_client.core.transport.Transport;
import io.github.fherbreteau.matrix_client.model.DeviceId;
import io.github.fherbreteau.matrix_client.model.RoomId;
import io.github.fherbreteau.matrix_client.model.UserId;
import io.github.fherbreteau.matrix_client.model.room.Visibility;
import java.time.Duration;
import java.util.concurrent.CompletableFuture;

/** Sends the requests of {@link ApplicationServiceImpl} without blocking. Thread-safe. */
final class AsyncApplicationServiceImpl implements AsyncApplicationService {

    private final ApplicationServiceImpl service;
    private final Transport transport;

    AsyncApplicationServiceImpl(ApplicationServiceImpl service, Transport transport) {
        this.service = service;
        this.transport = transport;
    }

    @Override
    public AsyncMatrixClient senderClient() {
        return service.senderClient().async();
    }

    @Override
    public AsyncMatrixClient client(UserId userId) {
        return service.client(userId).async();
    }

    @Override
    public AsyncMatrixClient client(UserId userId, DeviceId deviceId) {
        return service.client(userId, deviceId).async();
    }

    @Override
    public CompletableFuture<AsyncMatrixClient> login(UserId userId, DeviceId deviceId,
            String initialDeviceDisplayName) {
        return Futures.unwrap(Futures.compose(CompletableFuture.completedFuture(null), start -> Futures
                .apply(service.loginAsync(userId, deviceId, initialDeviceDisplayName), MatrixClientImpl::async)));
    }

    @Override
    public CompletableFuture<UserId> registerUser(String localpart) {
        return ApiCall.async(transport, () -> service.registerUserCall(localpart));
    }

    @Override
    public CompletableFuture<Duration> ping(String appserviceId, String transactionId) {
        return ApiCall.async(transport, () -> service.pingCall(appserviceId, transactionId));
    }

    @Override
    public CompletableFuture<Void> publishRoom(String networkId, RoomId roomId, Visibility visibility) {
        return ApiCall.async(transport, () -> service.publishRoomCall(networkId, roomId, visibility));
    }
}
