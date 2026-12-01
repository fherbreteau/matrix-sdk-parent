package io.github.fherbreteau.matrix_client.core.internal;

import java.net.URI;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

import io.github.fherbreteau.matrix_client.core.ProfileManagement;
import io.github.fherbreteau.matrix_client.core.auth.MatrixAuthentication;
import io.github.fherbreteau.matrix_client.core.codec.JsonCodec;
import io.github.fherbreteau.matrix_client.core.transport.HttpResponse;
import io.github.fherbreteau.matrix_client.core.transport.HttpTransport;
import io.github.fherbreteau.matrix_client.model.UserId;
import io.github.fherbreteau.matrix_client.model.profile.UserProfileResponse;

public class ProfileManagementImpl implements ProfileManagement {

    private final URI baseUri;
    private final HttpTransport transport;
    private final JsonCodec codec;
    private final MatrixAuthentication authentication;
    private final ErrorHandler handler;

    public ProfileManagementImpl(URI baseUri, HttpTransport transport, JsonCodec codec,
            MatrixAuthentication authentication) {
        this.baseUri = baseUri;
        this.transport = transport;
        this.codec = codec;
        this.authentication = authentication;
        handler = new ErrorHandler(codec);
    }

    @Override
    public UserProfileResponse getProfile(UserId userId) {
        URI profileUri = UriBuilder.fromBase(baseUri)
                .path("/_matrix/client/v3/profile/{userId}", Objects.requireNonNull(userId)).build();
        Map<String, String> authHeaders = authentication.buildAuthenticationHeaders(false);
        HttpResponse response = transport.get(profileUri, authHeaders);
        if (response.isSuccess()) {
            return codec.deserialize(response.body(), UserProfileResponse.class);
        }
        throw handler.handleException(response);
    }

    @Override
    @SuppressWarnings("unchecked")
    public Object getProfileKey(UserId userId, String keyName) {
        URI profileUri = UriBuilder.fromBase(baseUri).path("/_matrix/client/v3/profile/{userId}/{keyName}",
                Objects.requireNonNull(userId), Objects.requireNonNull(keyName)).build();
        Map<String, String> authHeaders = authentication.buildAuthenticationHeaders(false);
        HttpResponse response = transport.get(profileUri, authHeaders);
        if (response.isSuccess()) {
            Map<String, Object> body = codec.deserialize(response.body(), Map.class);
            return body.get(keyName);
        }
        throw handler.handleException(response);
    }

    @Override
    public void setProfileKey(UserId userId, String keyName, Object value) {
        URI profileUri = UriBuilder.fromBase(baseUri).path("/_matrix/client/v3/profile/{userId}/{keyName}",
                Objects.requireNonNull(userId), Objects.requireNonNull(keyName)).build();
        Map<String, Object> body = new LinkedHashMap<>();
        body.put(keyName, value);
        String requestBody = codec.serialize(body);
        Map<String, String> authHeaders = authentication.buildAuthenticationHeaders(true);
        HttpResponse response = transport.put(profileUri, authHeaders, requestBody);
        if (response.isSuccess()) {
            return;
        }
        throw handler.handleException(response);
    }

    @Override
    public void deleteProfileKey(UserId userId, String keyName) {
        URI profileUri = UriBuilder.fromBase(baseUri).path("/_matrix/client/v3/profile/{userId}/{keyName}",
                Objects.requireNonNull(userId), Objects.requireNonNull(keyName)).build();
        Map<String, String> authHeaders = authentication.buildAuthenticationHeaders(true);
        HttpResponse response = transport.delete(profileUri, authHeaders);
        if (response.isSuccess()) {
            return;
        }
        throw handler.handleException(response);
    }
}
