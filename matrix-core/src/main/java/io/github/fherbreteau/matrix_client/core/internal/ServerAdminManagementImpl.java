package io.github.fherbreteau.matrix_client.core.internal;

import java.net.URI;
import java.util.Objects;

import io.github.fherbreteau.matrix_client.core.ServerAdminManagement;
import io.github.fherbreteau.matrix_client.core.auth.MatrixAuthentication;
import io.github.fherbreteau.matrix_client.core.codec.JsonCodec;
import io.github.fherbreteau.matrix_client.core.internal.model.LockedBody;
import io.github.fherbreteau.matrix_client.core.internal.model.SuspendedBody;
import io.github.fherbreteau.matrix_client.core.transport.Response;
import io.github.fherbreteau.matrix_client.core.transport.Transport;
import io.github.fherbreteau.matrix_client.model.UserId;
import io.github.fherbreteau.matrix_client.model.admin.WhoIsResponse;

public class ServerAdminManagementImpl implements ServerAdminManagement {

    private final URI baseUri;
    private final Transport transport;
    private final JsonCodec codec;
    private final MatrixAuthentication authentication;
    private final ErrorHandler handler;

    public ServerAdminManagementImpl(URI baseUri, Transport transport, JsonCodec codec,
            MatrixAuthentication authentication) {
        this.baseUri = baseUri;
        this.transport = transport;
        this.codec = codec;
        this.authentication = authentication;
        handler = new ErrorHandler(codec);
    }

    @Override
    public boolean isLocked(UserId userId) {
        return isLockedCall(userId).execute(transport);
    }

    ApiCall<Boolean> isLockedCall(UserId userId) {
        URI uri = userUri("/_matrix/client/v1/admin/lock/{userId}", userId);
        return ApiCall.get(uri, authentication.buildAuthenticationHeaders(true), response -> {
            if (response.isSuccess()) {
                return codec.deserialize(response.body(), LockedBody.class).locked();
            }
            throw handler.handleException(response);
        });
    }

    @Override
    public void setLocked(UserId userId, boolean locked) {
        setLockedCall(userId, locked).execute(transport);
    }

    ApiCall<Void> setLockedCall(UserId userId, boolean locked) {
        URI uri = userUri("/_matrix/client/v1/admin/lock/{userId}", userId);
        String body = codec.serialize(new LockedBody(locked));
        return ApiCall.put(uri, authentication.buildAuthenticationHeaders(true), body, response -> {
            if (response.isSuccess()) {
                return null;
            }
            throw handler.handleException(response);
        });
    }

    @Override
    public boolean isSuspended(UserId userId) {
        return isSuspendedCall(userId).execute(transport);
    }

    ApiCall<Boolean> isSuspendedCall(UserId userId) {
        URI uri = userUri("/_matrix/client/v1/admin/suspend/{userId}", userId);
        return ApiCall.get(uri, authentication.buildAuthenticationHeaders(true), response -> {
            if (response.isSuccess()) {
                return codec.deserialize(response.body(), SuspendedBody.class).suspended();
            }
            throw handler.handleException(response);
        });
    }

    @Override
    public void setSuspended(UserId userId, boolean suspended) {
        setSuspendedCall(userId, suspended).execute(transport);
    }

    ApiCall<Void> setSuspendedCall(UserId userId, boolean suspended) {
        URI uri = userUri("/_matrix/client/v1/admin/suspend/{userId}", userId);
        String body = codec.serialize(new SuspendedBody(suspended));
        return ApiCall.put(uri, authentication.buildAuthenticationHeaders(true), body, response -> {
            if (response.isSuccess()) {
                return null;
            }
            throw handler.handleException(response);
        });
    }

    @Override
    public WhoIsResponse getWhoIs(UserId userId) {
        return getWhoIsCall(userId).execute(transport);
    }

    ApiCall<WhoIsResponse> getWhoIsCall(UserId userId) {
        URI uri = userUri("/_matrix/client/v3/admin/whois/{userId}", userId);
        return ApiCall.get(uri, authentication.buildAuthenticationHeaders(true), response -> {
            if (response.isSuccess()) {
                return codec.deserialize(response.body(), WhoIsResponse.class);
            }
            throw handler.handleException(response);
        });
    }

    private URI userUri(String path, UserId userId) {
        return UriBuilder.fromBase(baseUri).path(path, Objects.requireNonNull(userId)).build();
    }
}
