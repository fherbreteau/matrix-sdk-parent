package io.github.fherbreteau.matrix_client.core.internal;

import io.github.fherbreteau.matrix_client.core.async.AsyncUserDirectoryManagement;
import io.github.fherbreteau.matrix_client.core.transport.Transport;
import io.github.fherbreteau.matrix_client.model.UserId;
import io.github.fherbreteau.matrix_client.model.room.MutualRoomsResponse;
import io.github.fherbreteau.matrix_client.model.userdirectory.UserDirectorySearchRequest;
import io.github.fherbreteau.matrix_client.model.userdirectory.UserDirectorySearchResponse;
import java.util.concurrent.CompletableFuture;

/** Sends the requests of {@link UserDirectoryManagementImpl} without blocking. Thread-safe. */
final class AsyncUserDirectoryManagementImpl implements AsyncUserDirectoryManagement {

    private final UserDirectoryManagementImpl delegate;
    private final Transport transport;

    AsyncUserDirectoryManagementImpl(UserDirectoryManagementImpl delegate, Transport transport) {
        this.delegate = delegate;
        this.transport = transport;
    }

    @Override
    public CompletableFuture<UserDirectorySearchResponse> search(UserDirectorySearchRequest request) {
        return ApiCall.async(transport, () -> delegate.searchCall(request));
    }

    @Override
    public CompletableFuture<MutualRoomsResponse> getMutualRooms(UserId userId, String from, Integer limit) {
        return ApiCall.async(transport, () -> delegate.getMutualRoomsCall(userId, from, limit));
    }
}
