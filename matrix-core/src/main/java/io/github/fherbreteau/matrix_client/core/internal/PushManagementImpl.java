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
import io.github.fherbreteau.matrix_client.core.transport.HttpResponse;
import io.github.fherbreteau.matrix_client.core.transport.HttpTransport;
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
    private final HttpTransport transport;
    private final JsonCodec codec;
    private final MatrixAuthentication authentication;
    private final ErrorHandler handler;

    public PushManagementImpl(URI baseUri, HttpTransport transport, JsonCodec codec,
            MatrixAuthentication authentication) {
        this.baseUri = Objects.requireNonNull(baseUri);
        this.transport = Objects.requireNonNull(transport);
        this.codec = Objects.requireNonNull(codec);
        this.authentication = Objects.requireNonNull(authentication);
        handler = new ErrorHandler(codec);
    }

    @Override
    public PushRuleset getPushRules() {
        URI uri = UriBuilder.fromBase(baseUri).path("/_matrix/client/v3/pushrules/").build();
        HttpResponse response = transport.get(uri, headers());
        if (response.isSuccess()) {
            return codec.deserialize(response.body(), PushRulesResponse.class).global();
        }
        throw handler.handleException(response);
    }

    @Override
    public PushRule getPushRule(String kind, String ruleId) {
        URI uri = pushRuleUri(kind, ruleId, null).build();
        HttpResponse response = transport.get(uri, headers());
        if (response.isSuccess()) {
            return codec.deserialize(response.body(), PushRule.class);
        }
        throw handler.handleException(response);
    }

    @Override
    public void setPushRule(String kind, String ruleId, String before, String after, SetPushRuleRequest request) {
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
        HttpResponse response = transport.put(builder.build(), headers(), codec.serialize(request));
        if (!response.isSuccess()) {
            throw handler.handleException(response);
        }
    }

    @Override
    public void deletePushRule(String kind, String ruleId) {
        HttpResponse response = transport.delete(pushRuleUri(kind, ruleId, null).build(), headers());
        if (!response.isSuccess()) {
            throw handler.handleException(response);
        }
    }

    @Override
    public List<PushAction> getPushRuleActions(String kind, String ruleId) {
        URI uri = pushRuleUri(kind, ruleId, "actions").build();
        HttpResponse response = transport.get(uri, headers());
        if (response.isSuccess()) {
            return codec.deserialize(response.body(), ActionsBody.class).actions();
        }
        throw handler.handleException(response);
    }

    @Override
    public void setPushRuleActions(String kind, String ruleId, List<PushAction> actions) {
        HttpResponse response = transport.put(pushRuleUri(kind, ruleId, "actions").build(), headers(),
                codec.serialize(new ActionsBody(Objects.requireNonNull(actions))));
        if (!response.isSuccess()) {
            throw handler.handleException(response);
        }
    }

    @Override
    public boolean isPushRuleEnabled(String kind, String ruleId) {
        HttpResponse response = transport.get(pushRuleUri(kind, ruleId, "enabled").build(), headers());
        if (response.isSuccess()) {
            return codec.deserialize(response.body(), EnabledBody.class).enabled();
        }
        throw handler.handleException(response);
    }

    @Override
    public void setPushRuleEnabled(String kind, String ruleId, boolean enabled) {
        HttpResponse response = transport.put(pushRuleUri(kind, ruleId, "enabled").build(), headers(),
                codec.serialize(new EnabledBody(enabled)));
        if (!response.isSuccess()) {
            throw handler.handleException(response);
        }
    }

    @Override
    public List<Pusher> getPushers() {
        URI uri = UriBuilder.fromBase(baseUri).path("/_matrix/client/v3/pushers").build();
        HttpResponse response = transport.get(uri, headers());
        if (response.isSuccess()) {
            return codec.deserialize(response.body(), PushersResponse.class).pushers();
        }
        throw handler.handleException(response);
    }

    @Override
    public void setPusher(SetPusherRequest request) {
        HttpResponse response = transport.post(
                UriBuilder.fromBase(baseUri).path("/_matrix/client/v3/pushers/set").build(), headers(),
                codec.serialize(Objects.requireNonNull(request)));
        if (!response.isSuccess()) {
            throw handler.handleException(response);
        }
    }

    @Override
    public NotificationsResponse getNotifications(String from, Integer limit, String only) {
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
        HttpResponse response = transport.get(builder.build(), headers());
        if (response.isSuccess()) {
            return codec.deserialize(response.body(), NotificationsResponse.class);
        }
        throw handler.handleException(response);
    }

    @Override
    public void sendReceipt(RoomId roomId, String receiptType, EventId eventId, String threadId) {
        URI uri = UriBuilder.fromBase(baseUri)
                .path("/_matrix/client/v3/rooms/{roomId}/receipt/{receiptType}/{eventId}",
                        Objects.requireNonNull(roomId), requireText(receiptType, "receiptType"),
                        Objects.requireNonNull(eventId))
                .build();
        HttpResponse response = transport.post(uri, headers(), codec.serialize(new ReceiptRequest(threadId)));
        if (!response.isSuccess()) {
            throw handler.handleException(response);
        }
    }

    @Override
    public void setReadMarkers(RoomId roomId, SetReadMarkersRequest request) {
        URI uri = UriBuilder.fromBase(baseUri)
                .path("/_matrix/client/v3/rooms/{roomId}/read_markers", Objects.requireNonNull(roomId)).build();
        HttpResponse response = transport.post(uri, headers(), codec.serialize(Objects.requireNonNull(request)));
        if (!response.isSuccess()) {
            throw handler.handleException(response);
        }
    }

    @Override
    public void setTyping(RoomId roomId, SetTypingRequest request) {
        URI uri = UriBuilder.fromBase(baseUri).path("/_matrix/client/v3/rooms/{roomId}/typing/{userId}",
                Objects.requireNonNull(roomId), Objects.requireNonNull(authentication.userId())).build();
        HttpResponse response = transport.put(uri, headers(), codec.serialize(Objects.requireNonNull(request)));
        if (!response.isSuccess()) {
            throw handler.handleException(response);
        }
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
