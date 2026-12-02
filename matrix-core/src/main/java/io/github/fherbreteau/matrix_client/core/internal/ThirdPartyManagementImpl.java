package io.github.fherbreteau.matrix_client.core.internal;

import java.net.URI;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import io.github.fherbreteau.matrix_client.core.ThirdPartyManagement;
import io.github.fherbreteau.matrix_client.core.auth.MatrixAuthentication;
import io.github.fherbreteau.matrix_client.core.codec.JsonCodec;
import io.github.fherbreteau.matrix_client.core.codec.TypeRef;
import io.github.fherbreteau.matrix_client.core.transport.Response;
import io.github.fherbreteau.matrix_client.core.transport.Transport;
import io.github.fherbreteau.matrix_client.model.RoomAlias;
import io.github.fherbreteau.matrix_client.model.UserId;
import io.github.fherbreteau.matrix_client.model.thirdparty.Protocol;
import io.github.fherbreteau.matrix_client.model.thirdparty.ThirdPartyLocation;
import io.github.fherbreteau.matrix_client.model.thirdparty.ThirdPartyUser;

public class ThirdPartyManagementImpl implements ThirdPartyManagement {

    private final URI baseUri;
    private final Transport transport;
    private final JsonCodec codec;
    private final MatrixAuthentication authentication;
    private final ErrorHandler handler;

    public ThirdPartyManagementImpl(URI baseUri, Transport transport, JsonCodec codec,
            MatrixAuthentication authentication) {
        this.baseUri = baseUri;
        this.transport = transport;
        this.codec = codec;
        this.authentication = authentication;
        handler = new ErrorHandler(codec);
    }

    @Override
    public Map<String, Protocol> getProtocols() {
        URI uri = UriBuilder.fromBase(baseUri).path("/_matrix/client/v3/thirdparty/protocols").build();
        Response response = transport.get(uri, authentication.buildAuthenticationHeaders(true));
        if (response.isSuccess()) {
            return codec.deserialize(response.body(), new TypeRef<Map<String, Protocol>>() {
            });
        }
        throw handler.handleException(response);
    }

    @Override
    public Protocol getProtocol(String protocol) {
        URI uri = UriBuilder.fromBase(baseUri)
                .path("/_matrix/client/v3/thirdparty/protocol/{protocol}", Objects.requireNonNull(protocol)).build();
        Response response = transport.get(uri, authentication.buildAuthenticationHeaders(true));
        if (response.isSuccess()) {
            return codec.deserialize(response.body(), Protocol.class);
        }
        throw handler.handleException(response);
    }

    @Override
    public List<ThirdPartyLocation> getLocations(String protocol, Map<String, String> fields) {
        UriBuilder builder = UriBuilder.fromBase(baseUri).path("/_matrix/client/v3/thirdparty/location/{protocol}",
                Objects.requireNonNull(protocol));
        addFields(builder, fields);
        return getLocations(builder);
    }

    @Override
    public List<ThirdPartyLocation> getLocations(RoomAlias alias) {
        UriBuilder builder = UriBuilder.fromBase(baseUri).path("/_matrix/client/v3/thirdparty/location")
                .queryParam("alias", Objects.requireNonNull(alias));
        return getLocations(builder);
    }

    @Override
    public List<ThirdPartyUser> getUsers(String protocol, Map<String, String> fields) {
        UriBuilder builder = UriBuilder.fromBase(baseUri).path("/_matrix/client/v3/thirdparty/user/{protocol}",
                Objects.requireNonNull(protocol));
        addFields(builder, fields);
        return getUsers(builder);
    }

    @Override
    public List<ThirdPartyUser> getUsers(UserId userId) {
        UriBuilder builder = UriBuilder.fromBase(baseUri).path("/_matrix/client/v3/thirdparty/user")
                .queryParam("userid", Objects.requireNonNull(userId));
        return getUsers(builder);
    }

    private List<ThirdPartyLocation> getLocations(UriBuilder builder) {
        Response response = transport.get(builder.build(), authentication.buildAuthenticationHeaders(true));
        if (response.isSuccess()) {
            return codec.deserialize(response.body(), new TypeRef<List<ThirdPartyLocation>>() {
            });
        }
        throw handler.handleException(response);
    }

    private List<ThirdPartyUser> getUsers(UriBuilder builder) {
        Response response = transport.get(builder.build(), authentication.buildAuthenticationHeaders(true));
        if (response.isSuccess()) {
            return codec.deserialize(response.body(), new TypeRef<List<ThirdPartyUser>>() {
            });
        }
        throw handler.handleException(response);
    }

    private void addFields(UriBuilder builder, Map<String, String> fields) {
        if (fields != null) {
            fields.forEach((name, value) -> builder.queryParam("fields[" + name + "]", value));
        }
    }
}
