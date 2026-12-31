package io.github.fherbreteau.matrix_client.core.internal;

import io.github.fherbreteau.matrix_client.core.async.AsyncSynchronizer;
import io.github.fherbreteau.matrix_client.core.transport.Transport;
import io.github.fherbreteau.matrix_client.model.filter.Filter;
import io.github.fherbreteau.matrix_client.model.presence.Presence;
import io.github.fherbreteau.matrix_client.model.sync.SyncResponse;
import java.util.concurrent.CompletableFuture;

/** Sends the requests of {@link SynchronizerImpl} without blocking. Thread-safe. */
final class AsyncSynchronizerImpl implements AsyncSynchronizer {

    private final SynchronizerImpl delegate;
    private final Transport transport;

    AsyncSynchronizerImpl(SynchronizerImpl delegate, Transport transport) {
        this.delegate = delegate;
        this.transport = transport;
    }

    @Override
    public CompletableFuture<SyncResponse> syncImmediate(String filter, Boolean fullState, Presence presence,
            String since, Boolean useStateAfter) {
        return ApiCall.async(transport,
                () -> delegate.syncImmediateCall(filter, fullState, presence, since, useStateAfter));
    }

    @Override
    public CompletableFuture<SyncResponse> sync(String filter, Boolean fullState, Presence presence, String since,
            int timeout, Boolean useStateAfter) {
        return ApiCall.async(transport,
                () -> delegate.syncCall(filter, fullState, presence, since, timeout, useStateAfter));
    }

    @Override
    public CompletableFuture<String> registerFilter(Filter filter) {
        return ApiCall.async(transport, () -> delegate.registerFilterCall(filter));
    }

    @Override
    public CompletableFuture<Filter> getFilter(String filderId) {
        return ApiCall.async(transport, () -> delegate.getFilterCall(filderId));
    }
}
