package io.github.fherbreteau.matrix_client.core.internal;

import java.net.URI;

import io.github.fherbreteau.matrix_client.core.VoipManagement;
import io.github.fherbreteau.matrix_client.core.auth.MatrixAuthentication;
import io.github.fherbreteau.matrix_client.core.codec.JsonCodec;
import io.github.fherbreteau.matrix_client.core.transport.Response;
import io.github.fherbreteau.matrix_client.core.transport.Transport;
import io.github.fherbreteau.matrix_client.model.voip.TurnServerResponse;

public class VoipManagementImpl implements VoipManagement {

    private final URI baseUri;
    private final Transport transport;
    private final JsonCodec codec;
    private final MatrixAuthentication authentication;
    private final ErrorHandler handler;

    public VoipManagementImpl(URI baseUri, Transport transport, JsonCodec codec, MatrixAuthentication authentication) {
        this.baseUri = baseUri;
        this.transport = transport;
        this.codec = codec;
        this.authentication = authentication;
        handler = new ErrorHandler(codec);
    }

    @Override
    public TurnServerResponse getTurnServer() {
        return getTurnServerCall().execute(transport);
    }

    ApiCall<TurnServerResponse> getTurnServerCall() {
        URI uri = UriBuilder.fromBase(baseUri).path("/_matrix/client/v3/voip/turnServer").build();
        return ApiCall.get(uri, authentication.buildAuthenticationHeaders(true), response -> {
            if (response.isSuccess()) {
                return codec.deserialize(response.body(), TurnServerResponse.class);
            }
            throw handler.handleException(response);
        });
    }
}
