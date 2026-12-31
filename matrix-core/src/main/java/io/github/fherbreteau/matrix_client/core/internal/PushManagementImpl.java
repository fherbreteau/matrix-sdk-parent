package io.github.fherbreteau.matrix_client.core.internal;

import java.net.URI;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import io.github.fherbreteau.matrix_client.core.PushManagement;
import io.github.fherbreteau.matrix_client.core.auth.MatrixAuthentication;
import io.github.fherbreteau.matrix_client.core.codec.JsonCodec;
import io.github.fherbreteau.matrix_client.core.internal.model.ActionsBody;
import io.github.fherbreteau.matrix_client.core.internal.model.EnabledBody;
import io.github.fherbreteau.matrix_client.core.internal.model.PushRulesResponse;
import io.github.fherbreteau.matrix_client.core.internal.model.PushersResponse;
import io.github.fherbreteau.matrix_client.core.internal.model.ReceiptRequest;
import io.github.fherbreteau.matrix_client.core.transport.Response;
import io.github.fherbreteau.matrix_client.core.transport.Transport;
import io.github.fherbreteau.matrix_client.model.EventId;
import io.github.fherbreteau.matrix_client.model.RoomId;
import io.github.fherbreteau.matrix_client.model.push.NotificationsResponse;
import io.github.fherbreteau.matrix_client.model.push.Pusher;
import io.github.fherbreteau.matrix_client.model.push.PushAction;
import io.github.fherbreteau.matrix_client.model.push.PushRule;
import io.github.fherbreteau.matrix_client.model.push.PushRuleset;
import io.github.fherbreteau.matrix_client.model.push.SetPusherRequest;
import io.github.fherbreteau.matrix_client.model.push.SetPushRuleRequest;
import io.github.fherbreteau.matrix_client.model.receipt.SetReadMarkersRequest;
import io.github.fherbreteau.matrix_client.model.typing.SetTypingRequest;

public class PushManagementImpl implements PushManagement {

    private final URI baseUri;
    private final Transport transport;
    private final JsonCodec codec;
    private final MatrixAuthentication authentication;
    private final ErrorHandler handler;

    public PushManagementImpl(URI baseUri, Transport transport, JsonCodec codec, MatrixAuthentication authentication) {
        this.baseUri = Objects.requireNonNull(baseUri);
        this.transport = Objects.requireNonNull(transport);
        this.codec = Objects.requireNonNull(codec);
        this.authentication = Objects.requireNonNull(authentication);
        handler = new ErrorHandler(codec);
    }

    @Override
    public PushRuleset getPushRules() {
        return getPushRulesCall().execute(transport);
    }

    ApiCall<PushRuleset> getPushRulesCall() {
        URI uri = UriBuilder.fromBase(baseUri).path("/_matrix/client/v3/pushrules/").build();
        return ApiCall.get(uri, headers(), response -> {
            if (response.isSuccess()) {
                return codec.deserialize(response.body(), PushRulesResponse.class).global();
            }
            throw handler.handleException(response);
        });
    }

    @Override
    public PushRule getPushRule(String kind, String ruleId) {
        return getPushRuleCall(kind, ruleId).execute(transport);
    }

    ApiCall<PushRule> getPushRuleCall(String kind, String ruleId) {
        URI uri = pushRuleUri(kind, ruleId, null).build();
        return ApiCall.get(uri, headers(), response -> {
            if (response.isSuccess()) {
                return codec.deserialize(response.body(), PushRule.class);
            }
            throw handler.handleException(response);
        });
    }

    @Override
    public void setPushRule(String kind, String ruleId, String before, String after, SetPushRuleRequest request) {
        setPushRuleCall(kind, ruleId, before, after, request).execute(transport);
    }

    ApiCall<Void> setPushRuleCall(String kind, String ruleId, String before, String after, SetPushRuleRequest request) {
        Objects.requireNonNull(request);
        UriBuilder builder = pushRuleUri(kind, ruleId, null);
        if (before != null && after != null) {
            throw new IllegalArgumentException("before and after cannot both be set");
        }
        if (before != null) {
            builder.queryParam("before", before);
        }
        if (after != null) {
            builder.queryParam("after", after);
        }
        return ApiCall.put(builder.build(), headers(), codec.serialize(request), response -> {
            if (!response.isSuccess()) {
                throw handler.handleException(response);
            }
            return null;
        });
    }

    @Override
    public void deletePushRule(String kind, String ruleId) {
        deletePushRuleCall(kind, ruleId).execute(transport);
    }

    ApiCall<Void> deletePushRuleCall(String kind, String ruleId) {
        return ApiCall.delete(pushRuleUri(kind, ruleId, null).build(), headers(), response -> {
            if (!response.isSuccess()) {
                throw handler.handleException(response);
            }
            return null;
        });
    }

    @Override
    public List<PushAction> getPushRuleActions(String kind, String ruleId) {
        return getPushRuleActionsCall(kind, ruleId).execute(transport);
    }

    ApiCall<List<PushAction>> getPushRuleActionsCall(String kind, String ruleId) {
        URI uri = pushRuleUri(kind, ruleId, "actions").build();
        return ApiCall.get(uri, headers(), response -> {
            if (response.isSuccess()) {
                return codec.deserialize(response.body(), ActionsBody.class).actions();
            }
            throw handler.handleException(response);
        });
    }

    @Override
    public void setPushRuleActions(String kind, String ruleId, List<PushAction> actions) {
        setPushRuleActionsCall(kind, ruleId, actions).execute(transport);
    }

    ApiCall<Void> setPushRuleActionsCall(String kind, String ruleId, List<PushAction> actions) {
        return ApiCall.put(pushRuleUri(kind, ruleId, "actions").build(), headers(),
                codec.serialize(new ActionsBody(Objects.requireNonNull(actions))), response -> {
                    if (!response.isSuccess()) {
                        throw handler.handleException(response);
                    }
                    return null;
                });
    }

    @Override
    public boolean isPushRuleEnabled(String kind, String ruleId) {
        return isPushRuleEnabledCall(kind, ruleId).execute(transport);
    }

    ApiCall<Boolean> isPushRuleEnabledCall(String kind, String ruleId) {
        return ApiCall.get(pushRuleUri(kind, ruleId, "enabled").build(), headers(), response -> {
            if (response.isSuccess()) {
                return codec.deserialize(response.body(), EnabledBody.class).enabled();
            }
            throw handler.handleException(response);
        });
    }

    @Override
    public void setPushRuleEnabled(String kind, String ruleId, boolean enabled) {
        setPushRuleEnabledCall(kind, ruleId, enabled).execute(transport);
    }

    ApiCall<Void> setPushRuleEnabledCall(String kind, String ruleId, boolean enabled) {
        return ApiCall.put(pushRuleUri(kind, ruleId, "enabled").build(), headers(),
                codec.serialize(new EnabledBody(enabled)), response -> {
                    if (!response.isSuccess()) {
                        throw handler.handleException(response);
                    }
                    return null;
                });
    }

    @Override
    public List<Pusher> getPushers() {
        return getPushersCall().execute(transport);
    }

    ApiCall<List<Pusher>> getPushersCall() {
        URI uri = UriBuilder.fromBase(baseUri).path("/_matrix/client/v3/pushers").build();
        return ApiCall.get(uri, headers(), response -> {
            if (response.isSuccess()) {
                return codec.deserialize(response.body(), PushersResponse.class).pushers();
            }
            throw handler.handleException(response);
        });
    }

    @Override
    public void setPusher(SetPusherRequest request) {
        setPusherCall(request).execute(transport);
    }

    ApiCall<Void> setPusherCall(SetPusherRequest request) {
        return ApiCall.post(UriBuilder.fromBase(baseUri).path("/_matrix/client/v3/pushers/set").build(), headers(),
                codec.serialize(Objects.requireNonNull(request)), response -> {
                    if (!response.isSuccess()) {
                        throw handler.handleException(response);
                    }
                    return null;
                });
    }

    @Override
    public NotificationsResponse getNotifications(String from, Integer limit, String only) {
        return getNotificationsCall(from, limit, only).execute(transport);
    }

    ApiCall<NotificationsResponse> getNotificationsCall(String from, Integer limit, String only) {
        UriBuilder builder = UriBuilder.fromBase(baseUri).path("/_matrix/client/v3/notifications");
        if (from != null) {
            builder.queryParam("from", from);
        }
        if (limit != null) {
            builder.queryParam("limit", limit);
        }
        if (only != null) {
            builder.queryParam("only", only);
        }
        return ApiCall.get(builder.build(), headers(), response -> {
            if (response.isSuccess()) {
                return codec.deserialize(response.body(), NotificationsResponse.class);
            }
            throw handler.handleException(response);
        });
    }

    @Override
    public void sendReceipt(RoomId roomId, String receiptType, EventId eventId, String threadId) {
        sendReceiptCall(roomId, receiptType, eventId, threadId).execute(transport);
    }

    ApiCall<Void> sendReceiptCall(RoomId roomId, String receiptType, EventId eventId, String threadId) {
        URI uri = UriBuilder.fromBase(baseUri)
                .path("/_matrix/client/v3/rooms/{roomId}/receipt/{receiptType}/{eventId}",
                        Objects.requireNonNull(roomId), requireText(receiptType, "receiptType"),
                        Objects.requireNonNull(eventId))
                .build();
        return ApiCall.post(uri, headers(), codec.serialize(new ReceiptRequest(threadId)), response -> {
            if (!response.isSuccess()) {
                throw handler.handleException(response);
            }
            return null;
        });
    }

    @Override
    public void setReadMarkers(RoomId roomId, SetReadMarkersRequest request) {
        setReadMarkersCall(roomId, request).execute(transport);
    }

    ApiCall<Void> setReadMarkersCall(RoomId roomId, SetReadMarkersRequest request) {
        URI uri = UriBuilder.fromBase(baseUri)
                .path("/_matrix/client/v3/rooms/{roomId}/read_markers", Objects.requireNonNull(roomId)).build();
        return ApiCall.post(uri, headers(), codec.serialize(Objects.requireNonNull(request)), response -> {
            if (!response.isSuccess()) {
                throw handler.handleException(response);
            }
            return null;
        });
    }

    @Override
    public void setTyping(RoomId roomId, SetTypingRequest request) {
        setTypingCall(roomId, request).execute(transport);
    }

    ApiCall<Void> setTypingCall(RoomId roomId, SetTypingRequest request) {
        URI uri = UriBuilder.fromBase(baseUri).path("/_matrix/client/v3/rooms/{roomId}/typing/{userId}",
                Objects.requireNonNull(roomId), Objects.requireNonNull(authentication.userId())).build();
        return ApiCall.put(uri, headers(), codec.serialize(Objects.requireNonNull(request)), response -> {
            if (!response.isSuccess()) {
                throw handler.handleException(response);
            }
            return null;
        });
    }

    private UriBuilder pushRuleUri(String kind, String ruleId, String suffix) {
        UriBuilder builder = UriBuilder.fromBase(baseUri).path("/_matrix/client/v3/pushrules/global/{kind}/{ruleId}",
                requireText(kind, "kind"), requireText(ruleId, "ruleId"));
        return suffix == null ? builder : builder.path("/{suffix}", suffix);
    }

    private Map<String, String> headers() {
        return authentication.buildAuthenticationHeaders(true);
    }

    private static String requireText(String value, String name) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(name + " cannot be null or blank");
        }
        return value;
    }
}
