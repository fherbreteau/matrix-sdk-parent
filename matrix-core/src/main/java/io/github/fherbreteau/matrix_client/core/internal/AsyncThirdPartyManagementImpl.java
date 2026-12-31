package io.github.fherbreteau.matrix_client.core.internal;

import io.github.fherbreteau.matrix_client.core.async.AsyncThirdPartyManagement;
import io.github.fherbreteau.matrix_client.core.transport.Transport;
import io.github.fherbreteau.matrix_client.model.RoomAlias;
import io.github.fherbreteau.matrix_client.model.UserId;
import io.github.fherbreteau.matrix_client.model.thirdparty.Protocol;
import io.github.fherbreteau.matrix_client.model.thirdparty.ThirdPartyLocation;
import io.github.fherbreteau.matrix_client.model.thirdparty.ThirdPartyUser;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

/** Sends the requests of {@link ThirdPartyManagementImpl} without blocking. Thread-safe. */
final class AsyncThirdPartyManagementImpl implements AsyncThirdPartyManagement {

    private final ThirdPartyManagementImpl delegate;
    private final Transport transport;

    AsyncThirdPartyManagementImpl(ThirdPartyManagementImpl delegate, Transport transport) {
        this.delegate = delegate;
        this.transport = transport;
    }

    @Override
    public CompletableFuture<Map<String, Protocol>> getProtocols() {
        return ApiCall.async(transport, delegate::getProtocolsCall);
    }

    @Override
    public CompletableFuture<Protocol> getProtocol(String protocol) {
        return ApiCall.async(transport, () -> delegate.getProtocolCall(protocol));
    }

    @Override
    public CompletableFuture<List<ThirdPartyLocation>> getLocations(String protocol, Map<String, String> fields) {
        return ApiCall.async(transport, () -> delegate.getLocationsCall(protocol, fields));
    }

    @Override
    public CompletableFuture<List<ThirdPartyLocation>> getLocations(RoomAlias alias) {
        return ApiCall.async(transport, () -> delegate.getLocationsCall(alias));
    }

    @Override
    public CompletableFuture<List<ThirdPartyUser>> getUsers(String protocol, Map<String, String> fields) {
        return ApiCall.async(transport, () -> delegate.getUsersCall(protocol, fields));
    }

    @Override
    public CompletableFuture<List<ThirdPartyUser>> getUsers(UserId userId) {
        return ApiCall.async(transport, () -> delegate.getUsersCall(userId));
    }
}
