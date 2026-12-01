package io.github.fherbreteau.matrix_client.core.internal;

import java.net.URI;
import java.util.Map;

import io.github.fherbreteau.matrix_client.core.UserDirectoryManagement;
import io.github.fherbreteau.matrix_client.core.auth.MatrixAuthentication;
import io.github.fherbreteau.matrix_client.core.codec.JsonCodec;
import io.github.fherbreteau.matrix_client.core.transport.HttpResponse;
import io.github.fherbreteau.matrix_client.core.transport.HttpTransport;
import io.github.fherbreteau.matrix_client.model.UserId;
import io.github.fherbreteau.matrix_client.model.room.MutualRoomsResponse;
import io.github.fherbreteau.matrix_client.model.userdirectory.UserDirectorySearchRequest;
import io.github.fherbreteau.matrix_client.model.userdirectory.UserDirectorySearchResponse;

public class UserDirectoryManagementImpl implements UserDirectoryManagement {

    private final URI baseUri;
    private final HttpTransport transport;
    private final JsonCodec codec;
    private final MatrixAuthentication authentication;
    private final ErrorHandler handler;

    public UserDirectoryManagementImpl(URI baseUri, HttpTransport transport, JsonCodec codec,
            MatrixAuthentication authentication) {
        this.baseUri = baseUri;
        this.transport = transport;
        this.codec = codec;
        this.authentication = authentication;
        handler = new ErrorHandler(codec);
    }

    @Override
    public UserDirectorySearchResponse search(UserDirectorySearchRequest request) {
        URI searchUri = UriBuilder.fromBase(baseUri).path("/_matrix/client/v3/user_directory/search").build();
        Map<String, String> authHeaders = authentication.buildAuthenticationHeaders(true);
        String body = codec.serialize(request);
        HttpResponse response = transport.post(searchUri, authHeaders, body);
        if (response.isSuccess()) {
            return codec.deserialize(response.body(), UserDirectorySearchResponse.class);
        }
        throw handler.handleException(response);
    }

    @Override
    public MutualRoomsResponse getMutualRooms(UserId userId, String from, Integer limit) {
        UriBuilder builder = UriBuilder.fromBase(baseUri).path("/_matrix/client/v1/mutual_rooms").queryParam("user_id",
                java.util.Objects.requireNonNull(userId));
        if (from != null) {
            builder.queryParam("from", from);
        }
        if (limit != null) {
            builder.queryParam("limit", limit);
        }
        Map<String, String> authHeaders = authentication.buildAuthenticationHeaders(true);
        HttpResponse response = transport.get(builder.build(), authHeaders);
        if (response.isSuccess()) {
            return codec.deserialize(response.body(), MutualRoomsResponse.class);
        }
        throw handler.handleException(response);
    }
}
