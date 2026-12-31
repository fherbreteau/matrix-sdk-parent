package io.github.fherbreteau.matrix_client.core.internal;

import java.net.URI;
import java.util.Map;
import java.util.Objects;

import io.github.fherbreteau.matrix_client.core.UserDataManagement;
import io.github.fherbreteau.matrix_client.core.auth.MatrixAuthentication;
import io.github.fherbreteau.matrix_client.core.codec.JsonCodec;
import io.github.fherbreteau.matrix_client.core.internal.model.LoginTokenRequest;
import io.github.fherbreteau.matrix_client.core.internal.model.RoomTagsBody;
import io.github.fherbreteau.matrix_client.core.internal.model.TagBody;
import io.github.fherbreteau.matrix_client.core.transport.Response;
import io.github.fherbreteau.matrix_client.core.transport.Transport;
import io.github.fherbreteau.matrix_client.model.RoomId;
import io.github.fherbreteau.matrix_client.model.account.WhoAmIResponse;
import io.github.fherbreteau.matrix_client.model.auth.AuthenticationData;
import io.github.fherbreteau.matrix_client.model.auth.LoginTokenResponse;
import io.github.fherbreteau.matrix_client.model.events.EventContent;
import io.github.fherbreteau.matrix_client.model.events.UnknownEventContent;
import io.github.fherbreteau.matrix_client.model.events.account.Tag;

/**
 * UserDataManagementImpl
 */
public class UserDataManagementImpl implements UserDataManagement {

    private final URI baseUri;
    private final Transport transport;
    private final JsonCodec codec;
    private final MatrixAuthentication authentication;
    private final ErrorHandler handler;

    public UserDataManagementImpl(URI baseUri, Transport transport, JsonCodec codec,
            MatrixAuthentication authentication) {
        this.baseUri = baseUri;
        this.transport = transport;
        this.codec = codec;
        this.authentication = authentication;
        handler = new ErrorHandler(codec);
    }

    @Override
    public EventContent getAccountData(String type) {
        return getAccountDataCall(type).execute(transport);
    }

    ApiCall<EventContent> getAccountDataCall(String type) {
        URI accountDataUri = UriBuilder.fromBase(baseUri)
                .path("/_matrix/client/v3/user/{userId}/account_data/{type}", authentication.userId(), type).build();
        Map<String, String> authHeaders = authentication.buildAuthenticationHeaders(true);
        return ApiCall.get(accountDataUri, authHeaders, response -> {
            if (response.isSuccess()) {
                return deserializeEventContent(type, response.body());
            }
            throw handler.handleException(response);
        });
    }

    @Override
    public void setAccountData(EventContent event) {
        setAccountDataCall(event).execute(transport);
    }

    ApiCall<Void> setAccountDataCall(EventContent event) {
        Objects.requireNonNull(event);
        URI accountDataUri = UriBuilder.fromBase(baseUri).path("/_matrix/client/v3/user/{userId}/account_data/{type}",
                authentication.userId(), event.eventType()).build();
        Map<String, String> authHeaders = authentication.buildAuthenticationHeaders(true);
        return ApiCall.put(accountDataUri, authHeaders, serializeEventContent(event), response -> {
            if (response.isSuccess()) {
                return null;
            }
            throw handler.handleException(response);
        });
    }

    @Override
    public EventContent getRoomAccountData(RoomId roomId, String type) {
        return getRoomAccountDataCall(roomId, type).execute(transport);
    }

    ApiCall<EventContent> getRoomAccountDataCall(RoomId roomId, String type) {
        URI accountDataUri = UriBuilder.fromBase(baseUri)
                .path("/_matrix/client/v3/user/{userId}/rooms/{roomId}/account_data/{type}", authentication.userId(),
                        Objects.requireNonNull(roomId), type)
                .build();
        Map<String, String> authHeaders = authentication.buildAuthenticationHeaders(true);
        return ApiCall.get(accountDataUri, authHeaders, response -> {
            if (response.isSuccess()) {
                return deserializeEventContent(type, response.body());
            }
            throw handler.handleException(response);
        });
    }

    @Override
    public void setRoomAccountData(RoomId roomId, EventContent event) {
        setRoomAccountDataCall(roomId, event).execute(transport);
    }

    ApiCall<Void> setRoomAccountDataCall(RoomId roomId, EventContent event) {
        Objects.requireNonNull(event);
        URI accountDataUri = UriBuilder.fromBase(baseUri)
                .path("/_matrix/client/v3/user/{userId}/rooms/{roomId}/account_data/{type}", authentication.userId(),
                        Objects.requireNonNull(roomId), event.eventType())
                .build();
        Map<String, String> authHeaders = authentication.buildAuthenticationHeaders(true);
        return ApiCall.put(accountDataUri, authHeaders, serializeEventContent(event), response -> {
            if (response.isSuccess()) {
                return null;
            }
            throw handler.handleException(response);
        });
    }

    @Override
    public Map<String, Tag> getRoomTags(RoomId roomId) {
        return getRoomTagsCall(roomId).execute(transport);
    }

    ApiCall<Map<String, Tag>> getRoomTagsCall(RoomId roomId) {
        URI tagsUri = UriBuilder.fromBase(baseUri)
                .path("/_matrix/client/v3/user/{userId}/rooms/{roomId}/tags", authentication.userId(), roomId).build();
        Map<String, String> authHeaders = authentication.buildAuthenticationHeaders(true);
        return ApiCall.get(tagsUri, authHeaders, response -> {
            if (response.isSuccess()) {
                RoomTagsBody result = codec.deserialize(response.body(), RoomTagsBody.class);
                return result.tags();
            }
            throw handler.handleException(response);
        });
    }

    @Override
    public void addRoomTag(RoomId roomId, String tag, double order) {
        addRoomTagCall(roomId, tag, order).execute(transport);
    }

    ApiCall<Void> addRoomTagCall(RoomId roomId, String tag, double order) {
        URI tagUri = UriBuilder.fromBase(baseUri).path("/_matrix/client/v3/user/{userId}/rooms/{roomId}/tags/{tag}",
                authentication.userId(), roomId, tag).build();
        Map<String, String> authHeaders = authentication.buildAuthenticationHeaders(true);
        TagBody input = new TagBody(order);
        String body = codec.serialize(input);
        return ApiCall.put(tagUri, authHeaders, body, response -> {
            if (response.isSuccess()) {
                return null;
            }
            throw handler.handleException(response);
        });
    }

    @Override
    public void removeRoomTag(RoomId roomId, String tag) {
        removeRoomTagCall(roomId, tag).execute(transport);
    }

    ApiCall<Void> removeRoomTagCall(RoomId roomId, String tag) {
        URI tagUri = UriBuilder.fromBase(baseUri).path("/_matrix/client/v3/user/{userId}/rooms/{roomId}/tags/{tag}",
                authentication.userId(), roomId, tag).build();
        Map<String, String> authHeaders = authentication.buildAuthenticationHeaders(true);
        return ApiCall.delete(tagUri, authHeaders, response -> {
            if (response.isSuccess()) {
                return null;
            }
            throw handler.handleException(response);
        });
    }

    @Override
    public LoginTokenResponse getLoginToken(AuthenticationData data) {
        return getLoginTokenCall(data).execute(transport);
    }

    ApiCall<LoginTokenResponse> getLoginTokenCall(AuthenticationData data) {
        URI tagUri = UriBuilder.fromBase(baseUri).path("/_matrix/client/v1/login/get_token").build();
        Map<String, String> authHeaders = authentication.buildAuthenticationHeaders(true);
        LoginTokenRequest request = new LoginTokenRequest(data);
        String body = codec.serialize(request);
        return ApiCall.post(tagUri, authHeaders, body, response -> {
            if (response.isSuccess()) {
                return codec.deserialize(response.body(), LoginTokenResponse.class);
            }
            throw handler.handleUIAException(response);
        });
    }

    @Override
    public WhoAmIResponse whoAmI() {
        return whoAmICall().execute(transport);
    }

    ApiCall<WhoAmIResponse> whoAmICall() {
        URI whoAmIUri = UriBuilder.fromBase(baseUri).path("/_matrix/client/v3/account/whoami").build();
        Map<String, String> authHeaders = authentication.buildAuthenticationHeaders(true);
        return ApiCall.get(whoAmIUri, authHeaders, response -> {
            if (response.isSuccess()) {
                return codec.deserialize(response.body(), WhoAmIResponse.class);
            }
            throw handler.handleException(response);
        });
    }

    @SuppressWarnings("unchecked")
    private EventContent deserializeEventContent(String type, String body) {
        Map<String, Object> content = codec.deserialize(body, Map.class);
        return new UnknownEventContent(type, content);
    }

    private String serializeEventContent(EventContent event) {
        if (event instanceof UnknownEventContent unknown) {
            if (!event.eventType().equals(unknown.type())) {
                throw new IllegalArgumentException("Event content type does not match its payload type");
            }
            return codec.serialize(unknown.content());
        }
        return codec.serialize(event);
    }
}
