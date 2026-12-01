package io.github.fherbreteau.matrix_client.core.internal;

import java.net.URI;
import java.util.Map;
import java.util.Objects;

import io.github.fherbreteau.matrix_client.core.SpaceManagement;
import io.github.fherbreteau.matrix_client.core.auth.MatrixAuthentication;
import io.github.fherbreteau.matrix_client.core.codec.JsonCodec;
import io.github.fherbreteau.matrix_client.core.transport.HttpResponse;
import io.github.fherbreteau.matrix_client.core.transport.HttpTransport;
import io.github.fherbreteau.matrix_client.model.RoomId;
import io.github.fherbreteau.matrix_client.model.space.SpaceHierarchyResponse;

public class SpaceManagementImpl implements SpaceManagement {

    private final URI baseUri;
    private final HttpTransport transport;
    private final JsonCodec codec;
    private final MatrixAuthentication authentication;
    private final ErrorHandler handler;

    public SpaceManagementImpl(URI baseUri, HttpTransport transport, JsonCodec codec,
            MatrixAuthentication authentication) {
        this.baseUri = baseUri;
        this.transport = transport;
        this.codec = codec;
        this.authentication = authentication;
        handler = new ErrorHandler(codec);
    }

    @Override
    public SpaceHierarchyResponse getHierarchy(RoomId roomId, String from, Integer limit, Integer maxDepth,
            Boolean suggestedOnly) {
        UriBuilder builder = UriBuilder.fromBase(baseUri).path("/_matrix/client/v1/rooms/{roomId}/hierarchy",
                Objects.requireNonNull(roomId));
        if (from != null) {
            builder.queryParam("from", from);
        }
        if (limit != null) {
            builder.queryParam("limit", limit);
        }
        if (maxDepth != null) {
            builder.queryParam("max_depth", maxDepth);
        }
        if (suggestedOnly != null) {
            builder.queryParam("suggested_only", suggestedOnly);
        }
        Map<String, String> authHeaders = authentication.buildAuthenticationHeaders(true);
        HttpResponse response = transport.get(builder.build(), authHeaders);
        if (response.isSuccess()) {
            return codec.deserialize(response.body(), SpaceHierarchyResponse.class);
        }
        throw handler.handleException(response);
    }
}
