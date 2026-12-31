package io.github.fherbreteau.matrix_client.core.internal;

import java.net.URI;
import java.util.Map;
import java.util.Objects;

import io.github.fherbreteau.matrix_client.core.PresenceManagement;
import io.github.fherbreteau.matrix_client.core.auth.MatrixAuthentication;
import io.github.fherbreteau.matrix_client.core.codec.JsonCodec;
import io.github.fherbreteau.matrix_client.core.transport.Response;
import io.github.fherbreteau.matrix_client.core.transport.Transport;
import io.github.fherbreteau.matrix_client.model.UserId;
import io.github.fherbreteau.matrix_client.model.presence.PresenceResponse;
import io.github.fherbreteau.matrix_client.model.presence.SetPresenceRequest;

public class PresenceManagementImpl implements PresenceManagement {

    private final URI baseUri;
    private final Transport transport;
    private final JsonCodec codec;
    private final MatrixAuthentication authentication;
    private final ErrorHandler handler;

    public PresenceManagementImpl(URI baseUri, Transport transport, JsonCodec codec,
            MatrixAuthentication authentication) {
        this.baseUri = baseUri;
        this.transport = transport;
        this.codec = codec;
        this.authentication = authentication;
        handler = new ErrorHandler(codec);
    }

    @Override
    public PresenceResponse getPresence(UserId userId) {
        return getPresenceCall(userId).execute(transport);
    }

    ApiCall<PresenceResponse> getPresenceCall(UserId userId) {
        URI presenceUri = UriBuilder.fromBase(baseUri)
                .path("/_matrix/client/v3/presence/{userId}/status", Objects.requireNonNull(userId)).build();
        Map<String, String> authHeaders = authentication.buildAuthenticationHeaders(true);
        return ApiCall.get(presenceUri, authHeaders, response -> {
            if (response.isSuccess()) {
                return codec.deserialize(response.body(), PresenceResponse.class);
            }
            throw handler.handleException(response);
        });
    }

    @Override
    public void setPresence(UserId userId, SetPresenceRequest request) {
        setPresenceCall(userId, request).execute(transport);
    }

    ApiCall<Void> setPresenceCall(UserId userId, SetPresenceRequest request) {
        URI presenceUri = UriBuilder.fromBase(baseUri)
                .path("/_matrix/client/v3/presence/{userId}/status", Objects.requireNonNull(userId)).build();
        String body = codec.serialize(Objects.requireNonNull(request));
        Map<String, String> authHeaders = authentication.buildAuthenticationHeaders(true);
        return ApiCall.put(presenceUri, authHeaders, body, response -> {
            if (response.isSuccess()) {
                return null;
            }
            throw handler.handleException(response);
        });
    }
}
