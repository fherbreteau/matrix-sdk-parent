package io.github.fherbreteau.matrix_client.core.internal;

import io.github.fherbreteau.matrix_client.core.async.AsyncMessageSearchManagement;
import io.github.fherbreteau.matrix_client.core.transport.Transport;
import io.github.fherbreteau.matrix_client.model.EventId;
import io.github.fherbreteau.matrix_client.model.RoomId;
import io.github.fherbreteau.matrix_client.model.relations.RelationsResponse;
import io.github.fherbreteau.matrix_client.model.relations.ThreadsResponse;
import io.github.fherbreteau.matrix_client.model.search.SearchRequest;
import io.github.fherbreteau.matrix_client.model.search.SearchResponse;
import java.util.concurrent.CompletableFuture;

/** Sends the requests of {@link MessageSearchManagementImpl} without blocking. Thread-safe. */
final class AsyncMessageSearchManagementImpl implements AsyncMessageSearchManagement {

    private final MessageSearchManagementImpl delegate;
    private final Transport transport;

    AsyncMessageSearchManagementImpl(MessageSearchManagementImpl delegate, Transport transport) {
        this.delegate = delegate;
        this.transport = transport;
    }

    @Override
    public CompletableFuture<SearchResponse> search(SearchRequest request, String nextBatch) {
        return ApiCall.async(transport, () -> delegate.searchCall(request, nextBatch));
    }

    @Override
    public CompletableFuture<RelationsResponse> getRelations(RoomId roomId, EventId eventId, String relType,
            String eventType, String from, String to, Integer limit) {
        return ApiCall.async(transport,
                () -> delegate.getRelationsCall(roomId, eventId, relType, eventType, from, to, limit));
    }

    @Override
    public CompletableFuture<ThreadsResponse> getThreads(RoomId roomId, String from, Integer limit) {
        return ApiCall.async(transport, () -> delegate.getThreadsCall(roomId, from, limit));
    }
}
