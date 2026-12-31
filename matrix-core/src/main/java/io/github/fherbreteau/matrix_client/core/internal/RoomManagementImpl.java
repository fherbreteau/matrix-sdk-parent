package io.github.fherbreteau.matrix_client.core.internal;

import java.net.URI;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;

import io.github.fherbreteau.matrix_client.core.RoomManagement;
import io.github.fherbreteau.matrix_client.core.auth.MatrixAuthentication;
import io.github.fherbreteau.matrix_client.core.codec.JsonCodec;
import io.github.fherbreteau.matrix_client.core.codec.JsonSerializationMode;
import io.github.fherbreteau.matrix_client.core.exception.MatrixException;
import io.github.fherbreteau.matrix_client.core.exception.RoomUpgradeRequiredMatrixException.Feature;
import io.github.fherbreteau.matrix_client.core.internal.model.EventIdBody;
import io.github.fherbreteau.matrix_client.core.internal.model.Invite3pidRequest;
import io.github.fherbreteau.matrix_client.core.internal.model.MembersResponse;
import io.github.fherbreteau.matrix_client.core.internal.model.ReasonBody;
import io.github.fherbreteau.matrix_client.core.internal.model.ReportRequest;
import io.github.fherbreteau.matrix_client.core.internal.model.RoomAliasesResponse;
import io.github.fherbreteau.matrix_client.core.internal.model.RoomIdBody;
import io.github.fherbreteau.matrix_client.core.internal.model.UpgradeRoomResponse;
import io.github.fherbreteau.matrix_client.core.internal.model.VisibilityBody;
import io.github.fherbreteau.matrix_client.core.transport.Response;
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
import io.github.fherbreteau.matrix_client.model.events.state.room.JoinRules;
import io.github.fherbreteau.matrix_client.model.message.EventContextResponse;
import io.github.fherbreteau.matrix_client.model.message.MessagesResponse;
import io.github.fherbreteau.matrix_client.model.message.TimestampToEventResponse;
import io.github.fherbreteau.matrix_client.model.room.Direction;
import io.github.fherbreteau.matrix_client.model.room.InitialSyncResponse;
import io.github.fherbreteau.matrix_client.model.room.UpgradeRoomRequest;
import io.github.fherbreteau.matrix_client.model.room.Visibility;
import io.github.fherbreteau.matrix_client.model.room.membership.JoinedMembersResponse;
import io.github.fherbreteau.matrix_client.model.room.membership.BanRequest;
import io.github.fherbreteau.matrix_client.model.room.membership.InviteUserRequest;
import io.github.fherbreteau.matrix_client.model.room.membership.Invite3pid;
import io.github.fherbreteau.matrix_client.model.room.membership.JoinRoomRequest;
import io.github.fherbreteau.matrix_client.model.room.membership.KickRequest;
import io.github.fherbreteau.matrix_client.model.room.membership.RoomMember;
import io.github.fherbreteau.matrix_client.model.room.membership.ThirdPartySigned;
import io.github.fherbreteau.matrix_client.model.room.membership.UnbanRequest;
import io.github.fherbreteau.matrix_client.model.events.UnknownEventContent;

/**
 * RoomManagementImpl
 */
public class RoomManagementImpl implements RoomManagement {

    private final URI baseUri;
    private final RoomId roomId;
    private final Transport transport;
    private final JsonCodec codec;
    private final MatrixAuthentication authentication;
    private final EventMapperImpl eventMapper;
    private final ServerCompatibility compatibility;
    private final ErrorHandler handler;
    private final RoomVersions roomVersions;
    private final RoomContext context;

    public RoomManagementImpl(URI baseUri, RoomId roomId, Transport transport, JsonCodec codec,
            MatrixAuthentication authentication) {
        this(baseUri, roomId, transport, codec, authentication, new EventMapperImpl());
    }

    RoomManagementImpl(URI baseUri, RoomId roomId, Transport transport, JsonCodec codec,
            MatrixAuthentication authentication, EventMapperImpl eventMapper) {
        this(roomId, new RoomContext(baseUri, transport, codec, authentication, eventMapper,
                ServerCompatibility.unknown(), new RoomVersions(baseUri, transport, codec, authentication), false));
    }

    RoomManagementImpl(RoomId roomId, RoomContext context) {
        this.roomId = roomId;
        this.context = context;
        this.baseUri = context.baseUri();
        this.transport = context.transport();
        this.codec = context.codec();
        this.authentication = context.authentication();
        this.eventMapper = context.eventMapper();
        this.compatibility = context.compatibility();
        this.roomVersions = context.roomVersions();
        handler = new ErrorHandler(codec);
    }

    @Override
    public RoomId roomId() {
        return roomId;
    }

    @Override
    public void setAliasName(RoomAlias roomAlias) {
        setAliasNameCall(roomAlias).execute(transport);
    }

    ApiCall<Void> setAliasNameCall(RoomAlias roomAlias) {
        URI aliasUri = UriBuilder.fromBase(baseUri)
                .path("/_matrix/client/v3/directory/room/{roomAlias}", Objects.requireNonNull(roomAlias)).build();
        String body = codec.serialize(new RoomIdBody(roomId));
        Map<String, String> authHeaders = authentication.buildAuthenticationHeaders(true);
        return ApiCall.put(aliasUri, authHeaders, body, response -> {
            if (response.isSuccess()) {
                return null;
            }
            throw handler.handleException(response);
        });
    }

    @Override
    public void deleteAlias(RoomAlias roomAlias) {
        deleteAliasCall(roomAlias).execute(transport);
    }

    ApiCall<Void> deleteAliasCall(RoomAlias roomAlias) {
        URI aliasUri = UriBuilder.fromBase(baseUri)
                .path("/_matrix/client/v3/directory/room/{roomAlias}", Objects.requireNonNull(roomAlias)).build();
        Map<String, String> authHeaders = authentication.buildAuthenticationHeaders(true);
        return ApiCall.delete(aliasUri, authHeaders, response -> {
            if (response.isSuccess()) {
                return null;
            }
            throw handler.handleException(response);
        });
    }

    @Override
    public List<RoomAlias> getAliases() {
        return getAliasesCall().execute(transport);
    }

    ApiCall<List<RoomAlias>> getAliasesCall() {
        URI aliasesUri = UriBuilder.fromBase(baseUri).path("/_matrix/client/v3/rooms/{roomId}/aliases", roomId).build();
        Map<String, String> authHeaders = authentication.buildAuthenticationHeaders(true);
        return ApiCall.get(aliasesUri, authHeaders, response -> {
            if (response.isSuccess()) {
                RoomAliasesResponse roomAliases = codec.deserialize(response.body(), RoomAliasesResponse.class);
                return roomAliases.aliases();
            }
            throw handler.handleException(response);
        });
    }

    @Override
    public void invite(UserId userId, String reason) {
        inviteCall(userId, reason).execute(transport);
    }

    ApiCall<Void> inviteCall(UserId userId, String reason) {
        URI inviteUri = UriBuilder.fromBase(baseUri).path("/_matrix/client/v3/rooms/{roomId}/invite", roomId).build();
        Map<String, String> authHeaders = authentication.buildAuthenticationHeaders(true);
        InviteUserRequest request = new InviteUserRequest(reason, userId);
        String body = codec.serialize(request);
        return ApiCall.post(inviteUri, authHeaders, body, response -> {
            if (response.isSuccess()) {
                return null;
            }
            throw handler.handleException(response);
        });
    }

    @Override
    public void invite(Invite3pid invite3pid) {
        inviteCall(invite3pid).execute(transport);
    }

    ApiCall<Void> inviteCall(Invite3pid invite3pid) {
        URI inviteUri = UriBuilder.fromBase(baseUri).path("/_matrix/client/v3/rooms/{roomId}/invite", roomId).build();
        Map<String, String> authHeaders = authentication.buildAuthenticationHeaders(true);
        String body = codec.serialize(new Invite3pidRequest(invite3pid));
        return ApiCall.post(inviteUri, authHeaders, body, response -> {
            if (response.isSuccess()) {
                return null;
            }
            throw handler.handleException(response);
        });
    }

    @Override
    public void join(String reason, ThirdPartySigned thirdPartySigned) {
        joinCall(reason, thirdPartySigned).execute(transport);
    }

    ApiCall<Void> joinCall(String reason, ThirdPartySigned thirdPartySigned) {
        URI joinUri = UriBuilder.fromBase(baseUri).path("/_matrix/client/v3/rooms/{roomId}/join", roomId).build();
        Map<String, String> authHeaders = authentication.buildAuthenticationHeaders(true);
        JoinRoomRequest request = new JoinRoomRequest(reason, thirdPartySigned);
        String body = codec.serialize(request);
        return ApiCall.post(joinUri, authHeaders, body, response -> {
            if (response.isSuccess()) {
                return null;
            }
            throw handler.handleException(response);
        });
    }

    @Override
    public void forget() {
        forgetCall().execute(transport);
    }

    ApiCall<Void> forgetCall() {
        URI forgetUri = UriBuilder.fromBase(baseUri).path("/_matrix/client/v3/rooms/{roomId}/forget", roomId).build();
        Map<String, String> authHeaders = authentication.buildAuthenticationHeaders(true);
        return ApiCall.post(forgetUri, authHeaders, "{}", response -> {
            if (response.isSuccess()) {
                return null;
            }
            throw handler.handleException(response);
        });
    }

    @Override
    public void leave(String reason) {
        leaveCall(reason).execute(transport);
    }

    ApiCall<Void> leaveCall(String reason) {
        URI leaveUri = UriBuilder.fromBase(baseUri).path("/_matrix/client/v3/rooms/{roomId}/leave", roomId).build();
        Map<String, String> authHeaders = authentication.buildAuthenticationHeaders(true);
        ReasonBody request = new ReasonBody(reason);
        String body = codec.serialize(request);
        return ApiCall.post(leaveUri, authHeaders, body, response -> {
            if (response.isSuccess()) {
                return null;
            }
            throw handler.handleException(response);
        });
    }

    @Override
    public void kick(UserId userId, String reason) {
        kickCall(userId, reason).execute(transport);
    }

    ApiCall<Void> kickCall(UserId userId, String reason) {
        URI kickUri = UriBuilder.fromBase(baseUri).path("/_matrix/client/v3/rooms/{roomId}/kick", roomId).build();
        Map<String, String> authHeaders = authentication.buildAuthenticationHeaders(true);
        KickRequest request = new KickRequest(reason, userId);
        String body = codec.serialize(request);
        return ApiCall.post(kickUri, authHeaders, body, response -> {
            if (response.isSuccess()) {
                return null;
            }
            throw handler.handleException(response);
        });
    }

    @Override
    public void ban(UserId userId, String reason) {
        banCall(userId, reason).execute(transport);
    }

    ApiCall<Void> banCall(UserId userId, String reason) {
        URI banUri = UriBuilder.fromBase(baseUri).path("/_matrix/client/v3/rooms/{roomId}/ban", roomId).build();
        Map<String, String> authHeaders = authentication.buildAuthenticationHeaders(true);
        BanRequest request = new BanRequest(reason, userId);
        String body = codec.serialize(request);
        return ApiCall.post(banUri, authHeaders, body, response -> {
            if (response.isSuccess()) {
                return null;
            }
            throw handler.handleException(response);
        });
    }

    @Override
    public void unban(UserId userId, String reason) {
        unbanCall(userId, reason).execute(transport);
    }

    ApiCall<Void> unbanCall(UserId userId, String reason) {
        URI unbanUri = UriBuilder.fromBase(baseUri).path("/_matrix/client/v3/rooms/{roomId}/unban", roomId).build();
        Map<String, String> authHeaders = authentication.buildAuthenticationHeaders(true);
        UnbanRequest request = new UnbanRequest(reason, userId);
        String body = codec.serialize(request);
        return ApiCall.post(unbanUri, authHeaders, body, response -> {
            if (response.isSuccess()) {
                return null;
            }
            throw handler.handleException(response);
        });
    }

    @Override
    public Visibility getVisibility() {
        return getVisibilityCall().execute(transport);
    }

    ApiCall<Visibility> getVisibilityCall() {
        URI visibilityUri = UriBuilder.fromBase(baseUri).path("/_matrix/client/v3/directory/list/room/{roomId}", roomId)
                .build();
        Map<String, String> authHeaders = authentication.buildAuthenticationHeaders(true);
        return ApiCall.get(visibilityUri, authHeaders, response -> {
            if (response.isSuccess()) {
                VisibilityBody visibility = codec.deserialize(response.body(), VisibilityBody.class);
                return visibility.visibility();
            }
            throw handler.handleException(response);
        });
    }

    @Override
    public void setVisibility(Visibility visibility) {
        setVisibilityCall(visibility).execute(transport);
    }

    ApiCall<Void> setVisibilityCall(Visibility visibility) {
        URI visibilityUri = UriBuilder.fromBase(baseUri).path("/_matrix/client/v3/directory/list/room/{roomId}", roomId)
                .build();
        Map<String, String> authHeaders = authentication.buildAuthenticationHeaders(true);
        VisibilityBody input = new VisibilityBody(visibility);
        String body = codec.serialize(input);
        return ApiCall.put(visibilityUri, authHeaders, body, response -> {
            if (response.isSuccess()) {
                return null;
            }
            throw handler.handleException(response);
        });
    }

    @Override
    public RoomManagement upgrade(List<UserId> additionalCreators, String newVersion) {
        checkUpgrade(additionalCreators, newVersion);
        return room(upgradeCall(additionalCreators, newVersion).execute(transport));
    }

    /** Refuses additional creators when the new version does not support them; sends nothing. */
    void checkUpgrade(List<UserId> additionalCreators, String newVersion) {
        if (needsAdditionalCreators(additionalCreators)) {
            roomVersions.require(roomId, newVersion, Feature.ADDITIONAL_CREATORS);
        }
    }

    private static boolean needsAdditionalCreators(List<UserId> additionalCreators) {
        return additionalCreators != null && !additionalCreators.isEmpty();
    }

    RoomManagementImpl room(RoomId id) {
        return new RoomManagementImpl(id, context);
    }

    /** The request of {@code upgrade}, once the room version has been checked. */
    ApiCall<RoomId> upgradeCall(List<UserId> additionalCreators, String newVersion) {
        URI upgradeUri = UriBuilder.fromBase(baseUri).path("/_matrix/client/v3/rooms/{roomId}/upgrade", roomId).build();
        if (needsAdditionalCreators(additionalCreators)) {
            compatibility.checkParameter(ServerFeature.ADDITIONAL_CREATORS, "additional_creators");
        }
        UpgradeRoomRequest request = new UpgradeRoomRequest(additionalCreators, newVersion);
        String body = codec.serialize(request);
        Map<String, String> authHeaders = authentication.buildAuthenticationHeaders(true);
        return ApiCall.post(upgradeUri, authHeaders, body, response -> {
            if (response.isSuccess()) {
                UpgradeRoomResponse output = codec.deserialize(response.body(), UpgradeRoomResponse.class);
                roomVersions.remember(output.replacementRoom(), newVersion);
                return output.replacementRoom();
            }
            throw handler.handleException(response);
        });
    }

    @Override
    public ClientEvent getEvent(EventId eventId) {
        return getEventCall(eventId).execute(transport);
    }

    ApiCall<ClientEvent> getEventCall(EventId eventId) {
        URI eventUri = UriBuilder.fromBase(baseUri)
                .path("/_matrix/client/v3/rooms/{roomId}/event/{eventId}", roomId, Objects.requireNonNull(eventId))
                .build();
        Map<String, String> authHeaders = authentication.buildAuthenticationHeaders(true);
        return ApiCall.get(eventUri, authHeaders, response -> {
            if (response.isSuccess()) {
                return codec.deserialize(response.body(), ClientEvent.class);
            }
            throw handler.handleException(response);
        });
    }

    @Override
    public Map<UserId, RoomMember> getJoinedMembers() {
        return getJoinedMembersCall().execute(transport);
    }

    ApiCall<Map<UserId, RoomMember>> getJoinedMembersCall() {
        URI membersUri = UriBuilder.fromBase(baseUri).path("/_matrix/client/v3/rooms/{roomId}/joined_members", roomId)
                .build();
        Map<String, String> authHeaders = authentication.buildAuthenticationHeaders(true);
        return ApiCall.get(membersUri, authHeaders, response -> {
            if (response.isSuccess()) {
                return codec.deserialize(response.body(), JoinedMembersResponse.class).joined();
            }
            throw handler.handleException(response);
        });
    }

    @Override
    public List<ClientEvent> getMembers(String at, Membership membership, Membership notMembership) {
        return getMembersCall(at, membership, notMembership).execute(transport);
    }

    ApiCall<List<ClientEvent>> getMembersCall(String at, Membership membership, Membership notMembership) {
        UriBuilder builder = UriBuilder.fromBase(baseUri).path("/_matrix/client/v3/rooms/{roomId}/members", roomId);
        if (at != null) {
            builder.queryParam("at", at);
        }
        if (membership != null) {
            builder.queryParam("membership", membership.name().toLowerCase(Locale.ROOT));
        }
        if (notMembership != null) {
            builder.queryParam("not_membership", notMembership.name().toLowerCase(Locale.ROOT));
        }
        Map<String, String> authHeaders = authentication.buildAuthenticationHeaders(true);
        return ApiCall.get(builder.build(), authHeaders, response -> {
            if (response.isSuccess()) {
                return codec.deserialize(response.body(), MembersResponse.class).chunk();
            }
            throw handler.handleException(response);
        });
    }

    @Override
    public List<ClientEvent> getStates() {
        return getStatesCall().execute(transport);
    }

    ApiCall<List<ClientEvent>> getStatesCall() {
        URI statesUri = UriBuilder.fromBase(baseUri).path("/_matrix/client/v3/rooms/{roomId}/state", roomId).build();
        Map<String, String> authHeaders = authentication.buildAuthenticationHeaders(true);
        return ApiCall.get(statesUri, authHeaders, response -> {
            if (response.isSuccess()) {
                return List.of(codec.deserialize(response.body(), ClientEvent[].class));
            }
            throw handler.handleException(response);
        });
    }

    @Override
    public StateEventContent getStateContent(String eventType, String stateKey) {
        return getStateContentCall(eventType, stateKey).execute(transport);
    }

    ApiCall<StateEventContent> getStateContentCall(String eventType, String stateKey) {
        Objects.requireNonNull(eventType);
        Objects.requireNonNull(stateKey);
        URI contentUri = UriBuilder.fromBase(baseUri)
                .path("/_matrix/client/v3/rooms/{roomId}/state/{eventType}/{stateKey}", roomId, eventType, stateKey)
                .build();
        Map<String, String> authHeaders = authentication.buildAuthenticationHeaders(true);
        return ApiCall.get(contentUri, authHeaders, response -> {
            if (response.isSuccess()) {
                Map<String, Object> content = deserializeContent(response.body());
                EventContent mappedContent = eventMapper.map(eventType, content);
                if (mappedContent instanceof StateEventContent stateContent) {
                    return stateContent;
                }
                return new UnknownStateEventContent(eventType, content);
            }
            throw handler.handleException(response);
        });
    }

    @Override
    public ClientEvent getStateEvent(String eventType, String stateKey) {
        return getStateEventCall(eventType, stateKey).execute(transport);
    }

    ApiCall<ClientEvent> getStateEventCall(String eventType, String stateKey) {
        Objects.requireNonNull(eventType);
        Objects.requireNonNull(stateKey);
        return getStatesCall().map(states -> states.stream()
                .filter(event -> eventType.equals(event.type()) && stateKey.equals(event.stateKey())).findFirst()
                .orElseThrow(() -> new MatrixException("M_NOT_FOUND",
                        "No state event found for type " + eventType + " and state key " + stateKey)));
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> deserializeContent(String body) {
        return codec.deserialize(body, Map.class);
    }

    private String serializeEventContent(EventContent content) {
        if (content instanceof UnknownEventContent unknown) {
            return codec.serialize(unknown.content(), JsonSerializationMode.CANONICAL_JSON);
        }
        return codec.serialize(content, JsonSerializationMode.CANONICAL_JSON);
    }

    private record UnknownStateEventContent(String type, Map<String, Object> content) implements StateEventContent {

        @Override
        public String eventType() {
            return type;
        }
    }

    @Override
    public MessagesResponse getMessages(Direction direction, String filter, String from, Integer limit, String to) {
        return getMessagesCall(direction, filter, from, limit, to).execute(transport);
    }

    ApiCall<MessagesResponse> getMessagesCall(Direction direction, String filter, String from, Integer limit,
            String to) {
        UriBuilder builder = UriBuilder.fromBase(baseUri).path("/_matrix/client/v3/rooms/{roomId}/messages", roomId)
                .queryParam("dir", Objects.requireNonNull(direction)).queryParam("from", Objects.requireNonNull(from));
        if (filter != null) {
            builder.queryParam("filter", filter);
        }
        if (limit != null) {
            builder.queryParam("limit", limit);
        }
        if (to != null) {
            builder.queryParam("to", to);
        }
        Map<String, String> authHeaders = authentication.buildAuthenticationHeaders(true);
        return ApiCall.get(builder.build(), authHeaders, response -> {
            if (response.isSuccess()) {
                return codec.deserialize(response.body(), MessagesResponse.class);
            }
            throw handler.handleException(response);
        });
    }

    @Override
    public TimestampToEventResponse getClosestEventToTimestamp(Direction direction, Instant instant) {
        return getClosestEventToTimestampCall(direction, instant).execute(transport);
    }

    ApiCall<TimestampToEventResponse> getClosestEventToTimestampCall(Direction direction, Instant instant) {
        URI timestampUri = UriBuilder.fromBase(baseUri)
                .path("/_matrix/client/v1/rooms/{roomId}/timestamp_to_event", roomId)
                .queryParam("dir", Objects.requireNonNull(direction))
                .queryParam("ts", Objects.requireNonNull(instant).toEpochMilli()).build();
        Map<String, String> authHeaders = authentication.buildAuthenticationHeaders(true);
        return ApiCall.get(timestampUri, authHeaders, response -> {
            if (response.isSuccess()) {
                return codec.deserialize(response.body(), TimestampToEventResponse.class);
            }
            throw handler.handleException(response);
        });
    }

    @Override
    public InitialSyncResponse initialSync() {
        return initialSyncCall().execute(transport);
    }

    ApiCall<InitialSyncResponse> initialSyncCall() {
        URI initialSyncUri = UriBuilder.fromBase(baseUri).path("/_matrix/client/v3/rooms/{roomId}/initialSync", roomId)
                .build();
        Map<String, String> authHeaders = authentication.buildAuthenticationHeaders(true);
        return ApiCall.get(initialSyncUri, authHeaders, response -> {
            if (response.isSuccess()) {
                return codec.deserialize(response.body(), InitialSyncResponse.class);
            }
            throw handler.handleException(response);
        });
    }

    @Override
    public EventId sendState(String stateKey, StateEventContent content) {
        return sendState(stateKey, content, null);
    }

    @Override
    public EventId sendState(String stateKey, StateEventContent content, Instant timestamp) {
        Feature feature = checkState(stateKey, content, timestamp);
        if (feature != null) {
            roomVersions.require(roomId, feature);
        }
        return sendStateCall(stateKey, content, timestamp).execute(transport);
    }

    /** Checks the arguments of {@code sendState} and returns what the room version must support, or {@code null}. */
    Feature checkState(String stateKey, StateEventContent content, Instant timestamp) {
        checkTimestamp(timestamp);
        Objects.requireNonNull(content);
        Objects.requireNonNull(stateKey);
        return content instanceof JoinRules joinRules ? joinRuleFeature(joinRules.joinRule()) : null;
    }

    /** Same checks as {@code sendState}, without blocking. */
    CompletableFuture<Void> checkStateAsync(String stateKey, StateEventContent content, Instant timestamp) {
        Feature feature = checkState(stateKey, content, timestamp);
        return feature == null ? CompletableFuture.completedFuture(null) : roomVersions.requireAsync(roomId, feature);
    }

    /** The request of {@code sendState}, once its arguments and the room version have been checked. */
    ApiCall<EventId> sendStateCall(String stateKey, StateEventContent content, Instant timestamp) {
        URI stateUri = UriBuilder.fromBase(baseUri)
                .path("/_matrix/client/v3/rooms/{roomId}/state/{eventType}/{stateKey}", roomId, content.eventType(),
                        stateKey)
                .queryParam("ts", millis(timestamp)).build();
        String body = serializeEventContent(content);
        Map<String, String> authHeaders = authentication.buildAuthenticationHeaders(true);
        return ApiCall.put(stateUri, authHeaders, body, response -> {
            if (response.isSuccess()) {
                return codec.deserialize(response.body(), EventIdBody.class).eventId();
            }
            throw handler.handleException(response);
        });
    }

    private static Feature joinRuleFeature(JoinRules.JoinRule joinRule) {
        return switch (joinRule) {
        case KNOCK -> Feature.KNOCKING;
        case RESTRICTED -> Feature.RESTRICTED_JOIN_RULE;
        case KNOCK_RESTRICTED -> Feature.KNOCK_RESTRICTED_JOIN_RULE;
        case PUBLIC, INVITE, PRIVATE -> null;
        };
    }

    @Override
    public EventId sendMessage(String transactionId, RoomMessage content) {
        return sendMessage(transactionId, content, null);
    }

    @Override
    public EventId sendMessage(String transactionId, RoomMessage content, Instant timestamp) {
        return sendMessageCall(transactionId, content, timestamp).execute(transport);
    }

    ApiCall<EventId> sendMessageCall(String transactionId, RoomMessage content, Instant timestamp) {
        checkTimestamp(timestamp);
        Objects.requireNonNull(content);
        return sendCall(transactionId, content, timestamp);
    }

    @Override
    public EventId sendEvent(String transactionId, EventContent content) {
        return sendEvent(transactionId, content, null);
    }

    @Override
    public EventId sendEvent(String transactionId, EventContent content, Instant timestamp) {
        return sendEventCall(transactionId, content, timestamp).execute(transport);
    }

    ApiCall<EventId> sendEventCall(String transactionId, EventContent content, Instant timestamp) {
        checkTimestamp(timestamp);
        Objects.requireNonNull(content);
        if (content instanceof StateEventContent) {
            throw new IllegalArgumentException("State event contents must be sent with sendState");
        }
        return sendCall(transactionId, content, timestamp);
    }

    @Override
    public EventId sendRedaction(String transactionId, Redaction content) {
        return sendRedaction(transactionId, content, null);
    }

    @Override
    public EventId sendRedaction(String transactionId, Redaction content, Instant timestamp) {
        return sendRedactionCall(transactionId, content, timestamp).execute(transport);
    }

    ApiCall<EventId> sendRedactionCall(String transactionId, Redaction content, Instant timestamp) {
        checkTimestamp(timestamp);
        Objects.requireNonNull(content);
        return sendCall(transactionId, content, timestamp);
    }

    ApiCall<EventId> sendCall(String transactionId, EventContent content, Instant timestamp) {
        URI sendUri = UriBuilder
                .fromBase(baseUri).path("/_matrix/client/v3/rooms/{roomId}/send/{eventType}/{txnId}", roomId,
                        content.eventType(), Objects.requireNonNull(transactionId))
                .queryParam("ts", millis(timestamp)).build();
        String body = serializeEventContent(content);
        Map<String, String> authHeaders = authentication.buildAuthenticationHeaders(true);
        return ApiCall.put(sendUri, authHeaders, body, response -> {
            if (response.isSuccess()) {
                return codec.deserialize(response.body(), EventIdBody.class).eventId();
            }
            throw handler.handleException(response);
        });
    }

    /** Only an application service may set the time of an event, checked before any request. */
    private void checkTimestamp(Instant timestamp) {
        if (timestamp != null && !context.applicationService()) {
            throw new IllegalStateException("Only an application service can set the timestamp of an event");
        }
    }

    private static Long millis(Instant timestamp) {
        return timestamp == null ? null : timestamp.toEpochMilli();
    }

    @Override
    public EventId redactEvent(EventId eventId, String transactionId, String reason) {
        return redactEventCall(eventId, transactionId, reason).execute(transport);
    }

    ApiCall<EventId> redactEventCall(EventId eventId, String transactionId, String reason) {
        URI redactUri = UriBuilder.fromBase(baseUri).path("/_matrix/client/v3/rooms/{roomId}/redact/{eventId}/{txnId}",
                roomId, Objects.requireNonNull(eventId), Objects.requireNonNull(transactionId)).build();
        String body = codec.serialize(new ReasonBody(reason));
        Map<String, String> authHeaders = authentication.buildAuthenticationHeaders(true);
        return ApiCall.put(redactUri, authHeaders, body, response -> {
            if (response.isSuccess()) {
                return codec.deserialize(response.body(), EventIdBody.class).eventId();
            }
            throw handler.handleException(response);
        });
    }

    @Override
    public EventContextResponse getEventContext(EventId eventId, String filter, Integer limit) {
        return getEventContextCall(eventId, filter, limit).execute(transport);
    }

    ApiCall<EventContextResponse> getEventContextCall(EventId eventId, String filter, Integer limit) {
        UriBuilder builder = UriBuilder.fromBase(baseUri).path("/_matrix/client/v3/rooms/{roomId}/context/{eventId}",
                roomId, eventId);
        if (filter != null) {
            builder.queryParam("filter", filter);
        }
        if (limit != null) {
            builder.queryParam("limit", limit);
        }
        Map<String, String> authHeaders = authentication.buildAuthenticationHeaders(true);
        return ApiCall.get(builder.build(), authHeaders, response -> {
            if (response.isSuccess()) {
                return codec.deserialize(response.body(), EventContextResponse.class);
            }
            throw handler.handleException(response);
        });
    }

    @Override
    public void report(String reason) {
        reportCall(reason).execute(transport);
    }

    ApiCall<Void> reportCall(String reason) {
        URI reportUri = UriBuilder.fromBase(baseUri).path("/_matrix/client/v3/rooms/{roomId}/report", roomId).build();
        String body = codec.serialize(new ReportRequest(-100, reason));
        Map<String, String> authHeaders = authentication.buildAuthenticationHeaders(true);
        return ApiCall.post(reportUri, authHeaders, body, response -> {
            if (response.isSuccess()) {
                return null;
            }
            throw handler.handleException(response);
        });
    }

    @Override
    public void report(EventId eventId, String reason) {
        reportCall(eventId, reason).execute(transport);
    }

    ApiCall<Void> reportCall(EventId eventId, String reason) {
        URI reportUri = UriBuilder.fromBase(baseUri)
                .path("/_matrix/client/v3/rooms/{roomId}/report/{eventId}", roomId, Objects.requireNonNull(eventId))
                .build();
        String body = codec.serialize(new ReportRequest(-100, reason));
        Map<String, String> authHeaders = authentication.buildAuthenticationHeaders(true);
        return ApiCall.post(reportUri, authHeaders, body, response -> {
            if (response.isSuccess()) {
                return null;
            }
            throw handler.handleException(response);
        });
    }

}
