package io.github.fherbreteau.matrix_client.core.internal;

import io.github.fherbreteau.matrix_client.core.async.AsyncProfileManagement;
import io.github.fherbreteau.matrix_client.core.transport.Transport;
import io.github.fherbreteau.matrix_client.model.UserId;
import io.github.fherbreteau.matrix_client.model.profile.UserProfileResponse;
import java.util.concurrent.CompletableFuture;

/** Sends the requests of {@link ProfileManagementImpl} without blocking. Thread-safe. */
final class AsyncProfileManagementImpl implements AsyncProfileManagement {

    private final ProfileManagementImpl delegate;
    private final Transport transport;

    AsyncProfileManagementImpl(ProfileManagementImpl delegate, Transport transport) {
        this.delegate = delegate;
        this.transport = transport;
    }

    @Override
    public CompletableFuture<UserProfileResponse> getProfile(UserId userId) {
        return ApiCall.async(transport, () -> delegate.getProfileCall(userId));
    }

    @Override
    public CompletableFuture<Object> getProfileKey(UserId userId, String keyName) {
        return ApiCall.async(transport, () -> delegate.getProfileKeyCall(userId, keyName));
    }

    @Override
    public CompletableFuture<Void> setProfileKey(UserId userId, String keyName, Object value) {
        return ApiCall.async(transport, () -> delegate.setProfileKeyCall(userId, keyName, value));
    }

    @Override
    public CompletableFuture<Void> deleteProfileKey(UserId userId, String keyName) {
        return ApiCall.async(transport, () -> delegate.deleteProfileKeyCall(userId, keyName));
    }
}
