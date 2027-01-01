package io.github.fherbreteau.matrix_client.core.internal;

import io.github.fherbreteau.matrix_client.core.async.AsyncServerAdminManagement;
import io.github.fherbreteau.matrix_client.core.transport.Transport;
import io.github.fherbreteau.matrix_client.model.UserId;
import io.github.fherbreteau.matrix_client.model.admin.WhoIsResponse;
import java.util.concurrent.CompletableFuture;

/** Sends the requests of {@link ServerAdminManagementImpl} without blocking. Thread-safe. */
final class AsyncServerAdminManagementImpl implements AsyncServerAdminManagement {

    private final ServerAdminManagementImpl delegate;
    private final Transport transport;

    AsyncServerAdminManagementImpl(ServerAdminManagementImpl delegate, Transport transport) {
        this.delegate = delegate;
        this.transport = transport;
    }

    @Override
    public CompletableFuture<Boolean> isLocked(UserId userId) {
        return ApiCall.async(transport, () -> delegate.isLockedCall(userId));
    }

    @Override
    public CompletableFuture<Void> setLocked(UserId userId, boolean locked) {
        return ApiCall.async(transport, () -> delegate.setLockedCall(userId, locked));
    }

    @Override
    public CompletableFuture<Boolean> isSuspended(UserId userId) {
        return ApiCall.async(transport, () -> delegate.isSuspendedCall(userId));
    }

    @Override
    public CompletableFuture<Void> setSuspended(UserId userId, boolean suspended) {
        return ApiCall.async(transport, () -> delegate.setSuspendedCall(userId, suspended));
    }

    @Override
    public CompletableFuture<WhoIsResponse> getWhoIs(UserId userId) {
        return ApiCall.async(transport, () -> delegate.getWhoIsCall(userId));
    }
}
