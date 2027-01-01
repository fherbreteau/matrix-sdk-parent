package io.github.fherbreteau.matrix_client.core.internal;

import io.github.fherbreteau.matrix_client.core.async.AsyncSpaceManagement;
import io.github.fherbreteau.matrix_client.core.transport.Transport;
import io.github.fherbreteau.matrix_client.model.RoomId;
import io.github.fherbreteau.matrix_client.model.space.SpaceHierarchyResponse;
import java.util.concurrent.CompletableFuture;

/** Sends the requests of {@link SpaceManagementImpl} without blocking. Thread-safe. */
final class AsyncSpaceManagementImpl implements AsyncSpaceManagement {

    private final SpaceManagementImpl delegate;
    private final Transport transport;

    AsyncSpaceManagementImpl(SpaceManagementImpl delegate, Transport transport) {
        this.delegate = delegate;
        this.transport = transport;
    }

    @Override
    public CompletableFuture<SpaceHierarchyResponse> getHierarchy(RoomId roomId, String from, Integer limit,
            Integer maxDepth, Boolean suggestedOnly) {
        return ApiCall.async(transport, () -> delegate.getHierarchyCall(roomId, from, limit, maxDepth, suggestedOnly));
    }
}
