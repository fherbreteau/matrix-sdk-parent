package io.github.fherbreteau.matrix_client.core.internal;

import io.github.fherbreteau.matrix_client.core.async.AsyncRoomManagement;
import io.github.fherbreteau.matrix_client.core.transport.Transport;
import io.github.fherbreteau.matrix_client.model.EventId;
import io.github.fherbreteau.matrix_client.model.Membership;
import io.github.fherbreteau.matrix_client.model.RoomAlias;
import io.github.fherbreteau.matrix_client.model.RoomId;
import io.github.fherbreteau.matrix_client.model.UserId;
import io.github.fherbreteau.matrix_client.model.events.ClientEvent;
import io.github.fherbreteau.matrix_client.model.events.EventContent;
import io.github.fherbreteau.matrix_client.model.events.message.RoomMessage;
import io.github.fherbreteau.matrix_client.model.events.room.Redaction;
import io.github.fherbreteau.matrix_client.model.events.state.StateEventContent;
import io.github.fherbreteau.matrix_client.model.message.EventContextResponse;
import io.github.fherbreteau.matrix_client.model.message.MessagesResponse;
import io.github.fherbreteau.matrix_client.model.message.TimestampToEventResponse;
import io.github.fherbreteau.matrix_client.model.room.Direction;
import io.github.fherbreteau.matrix_client.model.room.InitialSyncResponse;
import io.github.fherbreteau.matrix_client.model.room.Visibility;
import io.github.fherbreteau.matrix_client.model.room.membership.Invite3pid;
import io.github.fherbreteau.matrix_client.model.room.membership.RoomMember;
import io.github.fherbreteau.matrix_client.model.room.membership.ThirdPartySigned;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.function.Supplier;

/** Sends the requests of {@link RoomManagementImpl} without blocking. Thread-safe. */
final class AsyncRoomManagementImpl implements AsyncRoomManagement {

    private final RoomManagementImpl delegate;
    private final Transport transport;

    AsyncRoomManagementImpl(RoomManagementImpl delegate, Transport transport) {
        this.delegate = delegate;
        this.transport = transport;
    }

    @Override
    public RoomId roomId() {
        return delegate.roomId();
    }

    @Override
    public CompletableFuture<Void> setAliasName(RoomAlias roomAlias) {
        return ApiCall.async(transport, () -> delegate.setAliasNameCall(roomAlias));
    }

    @Override
    public CompletableFuture<Void> deleteAlias(RoomAlias roomAlias) {
        return ApiCall.async(transport, () -> delegate.deleteAliasCall(roomAlias));
    }

    @Override
    public CompletableFuture<List<RoomAlias>> getAliases() {
        return ApiCall.async(transport, delegate::getAliasesCall);
    }

    @Override
    public CompletableFuture<Void> invite(UserId userId, String reason) {
        return ApiCall.async(transport, () -> delegate.inviteCall(userId, reason));
    }

    @Override
    public CompletableFuture<Void> invite(Invite3pid invite3pid) {
        return ApiCall.async(transport, () -> delegate.inviteCall(invite3pid));
    }

    @Override
    public CompletableFuture<Void> join(String reason, ThirdPartySigned thirdPartySigned) {
        return ApiCall.async(transport, () -> delegate.joinCall(reason, thirdPartySigned));
    }

    @Override
    public CompletableFuture<Void> forget() {
        return ApiCall.async(transport, delegate::forgetCall);
    }

    @Override
    public CompletableFuture<Void> leave(String reason) {
        return ApiCall.async(transport, () -> delegate.leaveCall(reason));
    }

    @Override
    public CompletableFuture<Void> kick(UserId userId, String reason) {
        return ApiCall.async(transport, () -> delegate.kickCall(userId, reason));
    }

    @Override
    public CompletableFuture<Void> ban(UserId userId, String reason) {
        return ApiCall.async(transport, () -> delegate.banCall(userId, reason));
    }

    @Override
    public CompletableFuture<Void> unban(UserId userId, String reason) {
        return ApiCall.async(transport, () -> delegate.unbanCall(userId, reason));
    }

    @Override
    public CompletableFuture<Visibility> getVisibility() {
        return ApiCall.async(transport, delegate::getVisibilityCall);
    }

    @Override
    public CompletableFuture<Void> setVisibility(Visibility visibility) {
        return ApiCall.async(transport, () -> delegate.setVisibilityCall(visibility));
    }

    @Override
    public CompletableFuture<AsyncRoomManagement> upgrade(List<UserId> additionalCreators, String newVersion) {
        return Futures.apply(ApiCall.async(transport, () -> {
            delegate.checkUpgrade(additionalCreators, newVersion);
            return delegate.upgradeCall(additionalCreators, newVersion);
        }), roomId -> new AsyncRoomManagementImpl(delegate.room(roomId), transport));
    }

    @Override
    public CompletableFuture<ClientEvent> getEvent(EventId eventId) {
        return ApiCall.async(transport, () -> delegate.getEventCall(eventId));
    }

    @Override
    public CompletableFuture<Map<UserId, RoomMember>> getJoinedMembers() {
        return ApiCall.async(transport, delegate::getJoinedMembersCall);
    }

    @Override
    public CompletableFuture<List<ClientEvent>> getMembers(String at, Membership membership, Membership notMembership) {
        return ApiCall.async(transport, () -> delegate.getMembersCall(at, membership, notMembership));
    }

    @Override
    public CompletableFuture<List<ClientEvent>> getStates() {
        return ApiCall.async(transport, delegate::getStatesCall);
    }

    @Override
    public CompletableFuture<StateEventContent> getStateContent(String eventType, String stateKey) {
        return ApiCall.async(transport, () -> delegate.getStateContentCall(eventType, stateKey));
    }

    @Override
    public CompletableFuture<ClientEvent> getStateEvent(String eventType, String stateKey) {
        return ApiCall.async(transport, () -> delegate.getStateEventCall(eventType, stateKey));
    }

    @Override
    public CompletableFuture<MessagesResponse> getMessages(Direction direction, String filter, String from,
            Integer limit, String to) {
        return ApiCall.async(transport, () -> delegate.getMessagesCall(direction, filter, from, limit, to));
    }

    @Override
    public CompletableFuture<TimestampToEventResponse> getClosestEventToTimestamp(Direction direction,
            Instant instant) {
        return ApiCall.async(transport, () -> delegate.getClosestEventToTimestampCall(direction, instant));
    }

    @Override
    public CompletableFuture<InitialSyncResponse> initialSync() {
        return ApiCall.async(transport, delegate::initialSyncCall);
    }

    @Override
    public CompletableFuture<EventId> sendState(String stateKey, StateEventContent content) {
        return sendState(stateKey, content, null);
    }

    @Override
    public CompletableFuture<EventId> sendState(String stateKey, StateEventContent content, Instant timestamp) {
        return after(() -> delegate.checkStateAsync(stateKey, content, timestamp),
                () -> delegate.sendStateCall(stateKey, content, timestamp));
    }

    @Override
    public CompletableFuture<EventId> sendMessage(String transactionId, RoomMessage content) {
        return sendMessage(transactionId, content, null);
    }

    @Override
    public CompletableFuture<EventId> sendMessage(String transactionId, RoomMessage content, Instant timestamp) {
        return ApiCall.async(transport, () -> delegate.sendMessageCall(transactionId, content, timestamp));
    }

    @Override
    public CompletableFuture<EventId> sendEvent(String transactionId, EventContent content) {
        return sendEvent(transactionId, content, null);
    }

    @Override
    public CompletableFuture<EventId> sendEvent(String transactionId, EventContent content, Instant timestamp) {
        return ApiCall.async(transport, () -> delegate.sendEventCall(transactionId, content, timestamp));
    }

    @Override
    public CompletableFuture<EventId> sendRedaction(String transactionId, Redaction content) {
        return sendRedaction(transactionId, content, null);
    }

    @Override
    public CompletableFuture<EventId> sendRedaction(String transactionId, Redaction content, Instant timestamp) {
        return ApiCall.async(transport, () -> delegate.sendRedactionCall(transactionId, content, timestamp));
    }

    @Override
    public CompletableFuture<EventId> redactEvent(EventId eventId, String transactionId, String reason) {
        return ApiCall.async(transport, () -> delegate.redactEventCall(eventId, transactionId, reason));
    }

    @Override
    public CompletableFuture<EventContextResponse> getEventContext(EventId eventId, String filter, Integer limit) {
        return ApiCall.async(transport, () -> delegate.getEventContextCall(eventId, filter, limit));
    }

    @Override
    public CompletableFuture<Void> report(String reason) {
        return ApiCall.async(transport, () -> delegate.reportCall(reason));
    }

    @Override
    public CompletableFuture<Void> report(EventId eventId, String reason) {
        return ApiCall.async(transport, () -> delegate.reportCall(eventId, reason));
    }

    /** Sends the call once the check succeeded; the failures of both complete the future. */
    private <T> CompletableFuture<T> after(Supplier<CompletableFuture<Void>> check, Supplier<ApiCall<T>> call) {
        return Futures
                .unwrap(Futures.compose(Futures.compose(CompletableFuture.completedFuture(null), start -> check.get()),
                        checked -> ApiCall.async(transport, call)));
    }
}
