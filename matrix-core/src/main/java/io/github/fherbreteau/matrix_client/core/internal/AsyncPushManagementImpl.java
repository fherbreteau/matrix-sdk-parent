package io.github.fherbreteau.matrix_client.core.internal;

import io.github.fherbreteau.matrix_client.core.async.AsyncPushManagement;
import io.github.fherbreteau.matrix_client.core.transport.Transport;
import io.github.fherbreteau.matrix_client.model.EventId;
import io.github.fherbreteau.matrix_client.model.RoomId;
import io.github.fherbreteau.matrix_client.model.push.NotificationsResponse;
import io.github.fherbreteau.matrix_client.model.push.PushAction;
import io.github.fherbreteau.matrix_client.model.push.PushRule;
import io.github.fherbreteau.matrix_client.model.push.PushRuleset;
import io.github.fherbreteau.matrix_client.model.push.Pusher;
import io.github.fherbreteau.matrix_client.model.push.SetPushRuleRequest;
import io.github.fherbreteau.matrix_client.model.push.SetPusherRequest;
import io.github.fherbreteau.matrix_client.model.receipt.SetReadMarkersRequest;
import io.github.fherbreteau.matrix_client.model.typing.SetTypingRequest;
import java.util.List;
import java.util.concurrent.CompletableFuture;

/** Sends the requests of {@link PushManagementImpl} without blocking. Thread-safe. */
final class AsyncPushManagementImpl implements AsyncPushManagement {

    private final PushManagementImpl delegate;
    private final Transport transport;

    AsyncPushManagementImpl(PushManagementImpl delegate, Transport transport) {
        this.delegate = delegate;
        this.transport = transport;
    }

    @Override
    public CompletableFuture<PushRuleset> getPushRules() {
        return ApiCall.async(transport, delegate::getPushRulesCall);
    }

    @Override
    public CompletableFuture<PushRule> getPushRule(String kind, String ruleId) {
        return ApiCall.async(transport, () -> delegate.getPushRuleCall(kind, ruleId));
    }

    @Override
    public CompletableFuture<Void> setPushRule(String kind, String ruleId, String before, String after,
            SetPushRuleRequest request) {
        return ApiCall.async(transport, () -> delegate.setPushRuleCall(kind, ruleId, before, after, request));
    }

    @Override
    public CompletableFuture<Void> deletePushRule(String kind, String ruleId) {
        return ApiCall.async(transport, () -> delegate.deletePushRuleCall(kind, ruleId));
    }

    @Override
    public CompletableFuture<List<PushAction>> getPushRuleActions(String kind, String ruleId) {
        return ApiCall.async(transport, () -> delegate.getPushRuleActionsCall(kind, ruleId));
    }

    @Override
    public CompletableFuture<Void> setPushRuleActions(String kind, String ruleId, List<PushAction> actions) {
        return ApiCall.async(transport, () -> delegate.setPushRuleActionsCall(kind, ruleId, actions));
    }

    @Override
    public CompletableFuture<Boolean> isPushRuleEnabled(String kind, String ruleId) {
        return ApiCall.async(transport, () -> delegate.isPushRuleEnabledCall(kind, ruleId));
    }

    @Override
    public CompletableFuture<Void> setPushRuleEnabled(String kind, String ruleId, boolean enabled) {
        return ApiCall.async(transport, () -> delegate.setPushRuleEnabledCall(kind, ruleId, enabled));
    }

    @Override
    public CompletableFuture<List<Pusher>> getPushers() {
        return ApiCall.async(transport, delegate::getPushersCall);
    }

    @Override
    public CompletableFuture<Void> setPusher(SetPusherRequest request) {
        return ApiCall.async(transport, () -> delegate.setPusherCall(request));
    }

    @Override
    public CompletableFuture<NotificationsResponse> getNotifications(String from, Integer limit, String only) {
        return ApiCall.async(transport, () -> delegate.getNotificationsCall(from, limit, only));
    }

    @Override
    public CompletableFuture<Void> sendReceipt(RoomId roomId, String receiptType, EventId eventId, String threadId) {
        return ApiCall.async(transport, () -> delegate.sendReceiptCall(roomId, receiptType, eventId, threadId));
    }

    @Override
    public CompletableFuture<Void> setReadMarkers(RoomId roomId, SetReadMarkersRequest request) {
        return ApiCall.async(transport, () -> delegate.setReadMarkersCall(roomId, request));
    }

    @Override
    public CompletableFuture<Void> setTyping(RoomId roomId, SetTypingRequest request) {
        return ApiCall.async(transport, () -> delegate.setTypingCall(roomId, request));
    }
}
