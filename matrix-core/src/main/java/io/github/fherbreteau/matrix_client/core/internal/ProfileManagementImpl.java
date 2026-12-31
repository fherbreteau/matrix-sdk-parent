package io.github.fherbreteau.matrix_client.core.internal;

import java.net.URI;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

import io.github.fherbreteau.matrix_client.core.ProfileManagement;
import io.github.fherbreteau.matrix_client.core.auth.MatrixAuthentication;
import io.github.fherbreteau.matrix_client.core.codec.JsonCodec;
import io.github.fherbreteau.matrix_client.core.transport.Response;
import io.github.fherbreteau.matrix_client.core.transport.Transport;
import io.github.fherbreteau.matrix_client.model.UserId;
import io.github.fherbreteau.matrix_client.model.profile.UserProfileResponse;

public class ProfileManagementImpl implements ProfileManagement {

    private final URI baseUri;
    private final Transport transport;
    private final JsonCodec codec;
    private final MatrixAuthentication authentication;
    private final ErrorHandler handler;
    private final ServerCompatibility compatibility;

    public ProfileManagementImpl(URI baseUri, Transport transport, JsonCodec codec,
            MatrixAuthentication authentication) {
        this(baseUri, transport, codec, authentication, ServerCompatibility.unknown());
    }

    ProfileManagementImpl(URI baseUri, Transport transport, JsonCodec codec, MatrixAuthentication authentication,
            ServerCompatibility compatibility) {
        this.compatibility = compatibility;
        this.baseUri = baseUri;
        this.transport = transport;
        this.codec = codec;
        this.authentication = authentication;
        handler = new ErrorHandler(codec);
    }

    @Override
    public UserProfileResponse getProfile(UserId userId) {
        return getProfileCall(userId).execute(transport);
    }

    ApiCall<UserProfileResponse> getProfileCall(UserId userId) {
        URI profileUri = UriBuilder.fromBase(baseUri)
                .path("/_matrix/client/v3/profile/{userId}", Objects.requireNonNull(userId)).build();
        Map<String, String> authHeaders = authentication.buildAuthenticationHeaders(false);
        return ApiCall.get(profileUri, authHeaders, response -> {
            if (response.isSuccess()) {
                return codec.deserialize(response.body(), UserProfileResponse.class);
            }
            throw handler.handleException(response);
        });
    }

    @Override
    @SuppressWarnings("unchecked")
    public Object getProfileKey(UserId userId, String keyName) {
        return getProfileKeyCall(userId, keyName).execute(transport);
    }

    ApiCall<Object> getProfileKeyCall(UserId userId, String keyName) {
        URI profileUri = UriBuilder.fromBase(baseUri).path("/_matrix/client/v3/profile/{userId}/{keyName}",
                Objects.requireNonNull(userId), Objects.requireNonNull(keyName)).build();
        Map<String, String> authHeaders = authentication.buildAuthenticationHeaders(false);
        checkKey(keyName);
        return ApiCall.get(profileUri, authHeaders, response -> {
            if (response.isSuccess()) {
                Map<String, Object> body = codec.deserialize(response.body(), Map.class);
                return body.get(keyName);
            }
            throw handler.handleException(response);
        });
    }

    @Override
    public void setProfileKey(UserId userId, String keyName, Object value) {
        setProfileKeyCall(userId, keyName, value).execute(transport);
    }

    ApiCall<Void> setProfileKeyCall(UserId userId, String keyName, Object value) {
        URI profileUri = UriBuilder.fromBase(baseUri).path("/_matrix/client/v3/profile/{userId}/{keyName}",
                Objects.requireNonNull(userId), Objects.requireNonNull(keyName)).build();
        Map<String, Object> body = new LinkedHashMap<>();
        body.put(keyName, value);
        String requestBody = codec.serialize(body);
        Map<String, String> authHeaders = authentication.buildAuthenticationHeaders(true);
        checkKey(keyName);
        return ApiCall.put(profileUri, authHeaders, requestBody, response -> {
            if (response.isSuccess()) {
                return null;
            }
            throw handler.handleException(response);
        });
    }

    @Override
    public void deleteProfileKey(UserId userId, String keyName) {
        deleteProfileKeyCall(userId, keyName).execute(transport);
    }

    ApiCall<Void> deleteProfileKeyCall(UserId userId, String keyName) {
        URI profileUri = UriBuilder.fromBase(baseUri).path("/_matrix/client/v3/profile/{userId}/{keyName}",
                Objects.requireNonNull(userId), Objects.requireNonNull(keyName)).build();
        Map<String, String> authHeaders = authentication.buildAuthenticationHeaders(true);
        checkKey(keyName);
        return ApiCall.delete(profileUri, authHeaders, response -> {
            if (response.isSuccess()) {
                return null;
            }
            throw handler.handleException(response);
        });
    }

    private void checkKey(String keyName) {
        if (!"displayname".equals(keyName) && !"avatar_url".equals(keyName)) {
            compatibility.checkEndpoint(ServerFeature.CUSTOM_PROFILE_FIELDS);
        }
    }
}
