package io.github.fherbreteau.matrix_client.core.internal;

import java.net.URI;
import java.util.Map;

import io.github.fherbreteau.matrix_client.core.UserDirectoryManagement;
import io.github.fherbreteau.matrix_client.core.auth.MatrixAuthentication;
import io.github.fherbreteau.matrix_client.core.codec.JsonCodec;
import io.github.fherbreteau.matrix_client.core.transport.Response;
import io.github.fherbreteau.matrix_client.core.transport.Transport;
import io.github.fherbreteau.matrix_client.model.UserId;
import io.github.fherbreteau.matrix_client.model.room.MutualRoomsResponse;
import io.github.fherbreteau.matrix_client.model.userdirectory.UserDirectorySearchRequest;
import io.github.fherbreteau.matrix_client.model.userdirectory.UserDirectorySearchResponse;
import java.util.Objects;

public class UserDirectoryManagementImpl implements UserDirectoryManagement {

    private final URI baseUri;
    private final Transport transport;
    private final JsonCodec codec;
    private final MatrixAuthentication authentication;
    private final ErrorHandler handler;
    private final ServerCompatibility compatibility;
    private final boolean applicationService;

    public UserDirectoryManagementImpl(URI baseUri, Transport transport, JsonCodec codec,
            MatrixAuthentication authentication) {
        this(baseUri, transport, codec, authentication, ServerCompatibility.unknown(), false);
    }

    UserDirectoryManagementImpl(URI baseUri, Transport transport, JsonCodec codec, MatrixAuthentication authentication,
            ServerCompatibility compatibility, boolean applicationService) {
        this.applicationService = applicationService;
        this.compatibility = compatibility;
        this.baseUri = baseUri;
        this.transport = transport;
        this.codec = codec;
        this.authentication = authentication;
        handler = new ErrorHandler(codec);
    }

    @Override
    public UserDirectorySearchResponse search(UserDirectorySearchRequest request) {
        return searchCall(request).execute(transport);
    }

    ApiCall<UserDirectorySearchResponse> searchCall(UserDirectorySearchRequest request) {
        URI searchUri = UriBuilder.fromBase(baseUri).path("/_matrix/client/v3/user_directory/search").build();
        Map<String, String> authHeaders = authentication.buildAuthenticationHeaders(true);
        String body = codec.serialize(request);
        return ApiCall.post(searchUri, authHeaders, body, response -> {
            if (response.isSuccess()) {
                return codec.deserialize(response.body(), UserDirectorySearchResponse.class);
            }
            throw handler.handleException(response);
        });
    }

    @Override
    public MutualRoomsResponse getMutualRooms(UserId userId, String from, Integer limit) {
        return getMutualRoomsCall(userId, from, limit).execute(transport);
    }

    ApiCall<MutualRoomsResponse> getMutualRoomsCall(UserId userId, String from, Integer limit) {
        // The endpoint names the other user user_id, which is also how an application service names who it acts as.
        if (applicationService) {
            throw new UnsupportedOperationException("Mutual rooms are not available to application service clients");
        }
        UriBuilder builder = UriBuilder.fromBase(baseUri).path("/_matrix/client/v1/mutual_rooms").queryParam("user_id",
                Objects.requireNonNull(userId));
        if (from != null) {
            builder.queryParam("from", from);
        }
        if (limit != null) {
            builder.queryParam("limit", limit);
        }
        Map<String, String> authHeaders = authentication.buildAuthenticationHeaders(true);
        compatibility.checkEndpoint(ServerFeature.MUTUAL_ROOMS);
        return ApiCall.get(builder.build(), authHeaders, response -> {
            if (response.isSuccess()) {
                return codec.deserialize(response.body(), MutualRoomsResponse.class);
            }
            throw handler.handleException(response);
        });
    }
}
