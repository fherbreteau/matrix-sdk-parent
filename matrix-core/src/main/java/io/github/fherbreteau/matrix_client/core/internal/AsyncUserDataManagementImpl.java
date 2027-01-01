package io.github.fherbreteau.matrix_client.core.internal;

import io.github.fherbreteau.matrix_client.core.async.AsyncUserDataManagement;
import io.github.fherbreteau.matrix_client.core.transport.Transport;
import io.github.fherbreteau.matrix_client.model.RoomId;
import io.github.fherbreteau.matrix_client.model.account.WhoAmIResponse;
import io.github.fherbreteau.matrix_client.model.auth.AuthenticationData;
import io.github.fherbreteau.matrix_client.model.auth.LoginTokenResponse;
import io.github.fherbreteau.matrix_client.model.events.EventContent;
import io.github.fherbreteau.matrix_client.model.events.account.Tag;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

/** Sends the requests of {@link UserDataManagementImpl} without blocking. Thread-safe. */
final class AsyncUserDataManagementImpl implements AsyncUserDataManagement {

    private final UserDataManagementImpl delegate;
    private final Transport transport;

    AsyncUserDataManagementImpl(UserDataManagementImpl delegate, Transport transport) {
        this.delegate = delegate;
        this.transport = transport;
    }

    @Override
    public CompletableFuture<EventContent> getAccountData(String type) {
        return ApiCall.async(transport, () -> delegate.getAccountDataCall(type));
    }

    @Override
    public CompletableFuture<Void> setAccountData(EventContent event) {
        return ApiCall.async(transport, () -> delegate.setAccountDataCall(event));
    }

    @Override
    public CompletableFuture<EventContent> getRoomAccountData(RoomId roomId, String type) {
        return ApiCall.async(transport, () -> delegate.getRoomAccountDataCall(roomId, type));
    }

    @Override
    public CompletableFuture<Void> setRoomAccountData(RoomId roomId, EventContent event) {
        return ApiCall.async(transport, () -> delegate.setRoomAccountDataCall(roomId, event));
    }

    @Override
    public CompletableFuture<Map<String, Tag>> getRoomTags(RoomId roomId) {
        return ApiCall.async(transport, () -> delegate.getRoomTagsCall(roomId));
    }

    @Override
    public CompletableFuture<Void> addRoomTag(RoomId roomId, String tag, double order) {
        return ApiCall.async(transport, () -> delegate.addRoomTagCall(roomId, tag, order));
    }

    @Override
    public CompletableFuture<Void> removeRoomTag(RoomId roomId, String tag) {
        return ApiCall.async(transport, () -> delegate.removeRoomTagCall(roomId, tag));
    }

    @Override
    public CompletableFuture<LoginTokenResponse> getLoginToken(AuthenticationData data) {
        return ApiCall.async(transport, () -> delegate.getLoginTokenCall(data));
    }

    @Override
    public CompletableFuture<WhoAmIResponse> whoAmI() {
        return ApiCall.async(transport, delegate::whoAmICall);
    }
}
