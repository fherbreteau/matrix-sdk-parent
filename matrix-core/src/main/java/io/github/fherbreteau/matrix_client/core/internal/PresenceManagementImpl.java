package io.github.fherbreteau.matrix_client.core.internal;

import java.net.URI;
import java.util.Map;
import java.util.Objects;

import io.github.fherbreteau.matrix_client.core.PresenceManagement;
import io.github.fherbreteau.matrix_client.core.auth.MatrixAuthentication;
import io.github.fherbreteau.matrix_client.core.codec.JsonCodec;
import io.github.fherbreteau.matrix_client.core.transport.HttpResponse;
import io.github.fherbreteau.matrix_client.core.transport.HttpTransport;
import io.github.fherbreteau.matrix_client.model.UserId;
import io.github.fherbreteau.matrix_client.model.presence.PresenceResponse;
import io.github.fherbreteau.matrix_client.model.presence.SetPresenceRequest;

public class PresenceManagementImpl implements PresenceManagement {

    private final URI baseUri;
    private final HttpTransport transport;
    private final JsonCodec codec;
    private final MatrixAuthentication authentication;
    private final ErrorHandler handler;

    public PresenceManagementImpl(URI baseUri, HttpTransport transport, JsonCodec codec,
            MatrixAuthentication authentication) {
        this.baseUri = baseUri;
        this.transport = transport;
        this.codec = codec;
        this.authentication = authentication;
        handler = new ErrorHandler(codec);
    }

    @Override
    public PresenceResponse getPresence(UserId userId) {
        URI presenceUri = UriBuilder.fromBase(baseUri)
                .path("/_matrix/client/v3/presence/{userId}/status", Objects.requireNonNull(userId)).build();
        Map<String, String> authHeaders = authentication.buildAuthenticationHeaders(true);
        HttpResponse response = transport.get(presenceUri, authHeaders);
        if (response.isSuccess()) {
            return codec.deserialize(response.body(), PresenceResponse.class);
        }
        throw handler.handleException(response);
    }

    @Override
    public void setPresence(UserId userId, SetPresenceRequest request) {
        URI presenceUri = UriBuilder.fromBase(baseUri)
                .path("/_matrix/client/v3/presence/{userId}/status", Objects.requireNonNull(userId)).build();
        String body = codec.serialize(Objects.requireNonNull(request));
        Map<String, String> authHeaders = authentication.buildAuthenticationHeaders(true);
        HttpResponse response = transport.put(presenceUri, authHeaders, body);
        if (response.isSuccess()) {
            return;
        }
        throw handler.handleException(response);
    }
}
