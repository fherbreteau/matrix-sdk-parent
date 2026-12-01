package io.github.fherbreteau.matrix_client.core.internal;

import java.net.URI;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import io.github.fherbreteau.matrix_client.core.ThirdPartyManagement;
import io.github.fherbreteau.matrix_client.core.auth.MatrixAuthentication;
import io.github.fherbreteau.matrix_client.core.codec.JsonCodec;
import io.github.fherbreteau.matrix_client.core.transport.HttpResponse;
import io.github.fherbreteau.matrix_client.core.transport.HttpTransport;
import io.github.fherbreteau.matrix_client.model.RoomAlias;
import io.github.fherbreteau.matrix_client.model.UserId;
import io.github.fherbreteau.matrix_client.model.thirdparty.Protocol;
import io.github.fherbreteau.matrix_client.model.thirdparty.ThirdPartyLocation;
import io.github.fherbreteau.matrix_client.model.thirdparty.ThirdPartyUser;

public class ThirdPartyManagementImpl implements ThirdPartyManagement {

    private final URI baseUri;
    private final HttpTransport transport;
    private final JsonCodec codec;
    private final MatrixAuthentication authentication;
    private final ErrorHandler handler;

    public ThirdPartyManagementImpl(URI baseUri, HttpTransport transport, JsonCodec codec,
            MatrixAuthentication authentication) {
        this.baseUri = baseUri;
        this.transport = transport;
        this.codec = codec;
        this.authentication = authentication;
        handler = new ErrorHandler(codec);
    }

    @Override
    @SuppressWarnings("unchecked")
    public Map<String, Protocol> getProtocols() {
        URI uri = UriBuilder.fromBase(baseUri).path("/_matrix/client/v3/thirdparty/protocols").build();
        HttpResponse response = transport.get(uri, authentication.buildAuthenticationHeaders(true));
        if (response.isSuccess()) {
            Map<String, Object> values = codec.deserialize(response.body(), Map.class);
            Map<String, Protocol> protocols = new LinkedHashMap<>();
            values.forEach(
                    (name, value) -> protocols.put(name, codec.deserialize(codec.serialize(value), Protocol.class)));
            return Map.copyOf(protocols);
        }
        throw handler.handleException(response);
    }

    @Override
    public Protocol getProtocol(String protocol) {
        URI uri = UriBuilder.fromBase(baseUri)
                .path("/_matrix/client/v3/thirdparty/protocol/{protocol}", Objects.requireNonNull(protocol)).build();
        HttpResponse response = transport.get(uri, authentication.buildAuthenticationHeaders(true));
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
        HttpResponse response = transport.get(builder.build(), authentication.buildAuthenticationHeaders(true));
        if (response.isSuccess()) {
            return deserializeList(response.body(), ThirdPartyLocation.class);
        }
        throw handler.handleException(response);
    }

    private List<ThirdPartyUser> getUsers(UriBuilder builder) {
        HttpResponse response = transport.get(builder.build(), authentication.buildAuthenticationHeaders(true));
        if (response.isSuccess()) {
            return deserializeList(response.body(), ThirdPartyUser.class);
        }
        throw handler.handleException(response);
    }

    @SuppressWarnings("unchecked")
    private <T> List<T> deserializeList(String body, Class<T> elementType) {
        List<Object> values = codec.deserialize(body, List.class);
        List<T> result = new ArrayList<>(values.size());
        for (Object value : values) {
            result.add(codec.deserialize(codec.serialize(value), elementType));
        }
        return List.copyOf(result);
    }

    private void addFields(UriBuilder builder, Map<String, String> fields) {
        if (fields != null) {
            fields.forEach((name, value) -> builder.queryParam("fields[" + name + "]", value));
        }
    }
}
