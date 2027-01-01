package io.github.fherbreteau.matrix_client.core.internal;

import io.github.fherbreteau.matrix_client.core.async.AsyncVoipManagement;
import io.github.fherbreteau.matrix_client.core.transport.Transport;
import io.github.fherbreteau.matrix_client.model.voip.TurnServerResponse;
import java.util.concurrent.CompletableFuture;

/** Sends the requests of {@link VoipManagementImpl} without blocking. Thread-safe. */
final class AsyncVoipManagementImpl implements AsyncVoipManagement {

    private final VoipManagementImpl delegate;
    private final Transport transport;

    AsyncVoipManagementImpl(VoipManagementImpl delegate, Transport transport) {
        this.delegate = delegate;
        this.transport = transport;
    }

    @Override
    public CompletableFuture<TurnServerResponse> getTurnServer() {
        return ApiCall.async(transport, delegate::getTurnServerCall);
    }
}
