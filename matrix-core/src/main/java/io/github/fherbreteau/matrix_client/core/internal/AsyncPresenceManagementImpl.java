package io.github.fherbreteau.matrix_client.core.internal;

import io.github.fherbreteau.matrix_client.core.async.AsyncPresenceManagement;
import io.github.fherbreteau.matrix_client.core.transport.Transport;
import io.github.fherbreteau.matrix_client.model.UserId;
import io.github.fherbreteau.matrix_client.model.presence.PresenceResponse;
import io.github.fherbreteau.matrix_client.model.presence.SetPresenceRequest;
import java.util.concurrent.CompletableFuture;

/** Sends the requests of {@link PresenceManagementImpl} without blocking. Thread-safe. */
final class AsyncPresenceManagementImpl implements AsyncPresenceManagement {

    private final PresenceManagementImpl delegate;
    private final Transport transport;

    AsyncPresenceManagementImpl(PresenceManagementImpl delegate, Transport transport) {
        this.delegate = delegate;
        this.transport = transport;
    }

    @Override
    public CompletableFuture<PresenceResponse> getPresence(UserId userId) {
        return ApiCall.async(transport, () -> delegate.getPresenceCall(userId));
    }

    @Override
    public CompletableFuture<Void> setPresence(UserId userId, SetPresenceRequest request) {
        return ApiCall.async(transport, () -> delegate.setPresenceCall(userId, request));
    }
}
