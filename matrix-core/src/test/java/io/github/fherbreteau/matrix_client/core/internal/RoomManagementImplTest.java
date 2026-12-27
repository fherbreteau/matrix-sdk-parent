package io.github.fherbreteau.matrix_client.core.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.catchThrowable;

import java.net.URI;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.URL;
import java.net.URLConnection;
import java.net.URLStreamHandler;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.Enumeration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import io.github.fherbreteau.matrix_client.core.JsonCodecTester;
import io.github.fherbreteau.matrix_client.core.codec.JsonSerializationMode;
import io.github.fherbreteau.matrix_client.core.RoomManagement;
import io.github.fherbreteau.matrix_client.core.auth.MatrixAuthentication;
import io.github.fherbreteau.matrix_client.core.exception.MatrixException;
import io.github.fherbreteau.matrix_client.core.internal.model.ErrorBody;
import io.github.fherbreteau.matrix_client.model.events.UnknownEventContent;
import io.github.fherbreteau.matrix_client.core.internal.model.EventIdBody;
import io.github.fherbreteau.matrix_client.core.internal.model.Invite3pidRequest;
import io.github.fherbreteau.matrix_client.core.internal.model.MembersResponse;
import io.github.fherbreteau.matrix_client.core.internal.model.ReasonBody;
import io.github.fherbreteau.matrix_client.core.internal.model.ReportRequest;
import io.github.fherbreteau.matrix_client.core.internal.model.RoomAliasesResponse;
import io.github.fherbreteau.matrix_client.core.internal.model.RoomIdBody;
import io.github.fherbreteau.matrix_client.core.internal.model.UpgradeRoomResponse;
import io.github.fherbreteau.matrix_client.core.internal.model.VisibilityBody;
import io.github.fherbreteau.matrix_client.core.transport.Method;
import io.github.fherbreteau.matrix_client.core.transport.Request;
import io.github.fherbreteau.matrix_client.core.transport.Response;
import io.github.fherbreteau.matrix_client.core.transport.Transport;
import io.github.fherbreteau.matrix_client.model.EventId;
import io.github.fherbreteau.matrix_client.model.Membership;
import io.github.fherbreteau.matrix_client.model.RoomAlias;
import io.github.fherbreteau.matrix_client.model.RoomId;
import io.github.fherbreteau.matrix_client.model.UserId;
import io.github.fherbreteau.matrix_client.model.events.ClientEvent;
import io.github.fherbreteau.matrix_client.model.events.EventContent;
import io.github.fherbreteau.matrix_client.model.events.EventRegister;
import io.github.fherbreteau.matrix_client.model.events.e2ee.Encrypted;
import io.github.fherbreteau.matrix_client.model.events.message.RoomMessage;
import io.github.fherbreteau.matrix_client.model.events.state.StateEventContent;
import io.github.fherbreteau.matrix_client.model.events.verification.VerificationStart;
import io.github.fherbreteau.matrix_client.model.message.EventContextResponse;
import io.github.fherbreteau.matrix_client.model.message.MessagesResponse;
import io.github.fherbreteau.matrix_client.model.message.TimestampToEventResponse;
import io.github.fherbreteau.matrix_client.model.room.Direction;
import io.github.fherbreteau.matrix_client.model.room.InitialSyncResponse;
import io.github.fherbreteau.matrix_client.model.room.Visibility;
import io.github.fherbreteau.matrix_client.model.room.UpgradeRoomRequest;
import io.github.fherbreteau.matrix_client.model.room.membership.BanRequest;
import io.github.fherbreteau.matrix_client.model.room.membership.Invite3pid;
import io.github.fherbreteau.matrix_client.model.room.membership.InviteUserRequest;
import io.github.fherbreteau.matrix_client.model.room.membership.JoinRoomRequest;
import io.github.fherbreteau.matrix_client.model.room.membership.JoinedMembersResponse;
import io.github.fherbreteau.matrix_client.model.room.membership.KickRequest;
import io.github.fherbreteau.matrix_client.model.room.membership.RoomMember;
import io.github.fherbreteau.matrix_client.model.room.membership.ThirdPartySigned;
import io.github.fherbreteau.matrix_client.model.room.membership.UnbanRequest;
import io.github.fherbreteau.matrix_client.model.events.message.TextMessage;
import io.github.fherbreteau.matrix_client.model.events.room.Redaction;

class RoomManagementImplTest {

    @BeforeAll
    static void configureEventRegister() {
        ClassLoader current = Thread.currentThread().getContextClassLoader();
        Thread.currentThread().setContextClassLoader(new EventRegisterClassLoader(current));
    }

    private static final URI BASE_URI = URI.create("https://matrix.example/");
    private static final RoomId ROOM_ID = RoomId.of("!room:matrix.example");
    private static final UserId USER_ID = UserId.of("@alice:matrix.example");
    private static final EventId EVENT_ID = new EventId("$event:matrix.example");
    private static final Map<String, String> AUTH_HEADERS = Map.of("Authorization", "Bearer test-token");

    private final JsonCodecTester codec = new JsonCodecTester();
    private final RecordingTransport transport = new RecordingTransport();
    private final MatrixAuthentication authentication = new MatrixAuthentication() {
        @Override
        public boolean isAuthenticated() {
            return true;
        }

        @Override
        public Map<String, String> buildAuthenticationHeaders(boolean required) {
            assertThat(required).isTrue();
            return AUTH_HEADERS;
        }

        @Override
        public UserId userId() {
            return USER_ID;
        }
    };

    private RoomManagementImpl room;

    @BeforeEach
    void setUp() {
        codec.reset();
        transport.reset();
        EventMapperImpl eventMapper = new EventMapperImpl(false);
        eventMapper.registerEvent("m.room.name", TestStateContent.class);
        eventMapper.registerEvent("m.room.message", RoomMessage.class);
        eventMapper.registerMessage("m.room.message", "m.text", TextMessage.class);
        room = new RoomManagementImpl(BASE_URI, ROOM_ID, transport, codec, authentication, eventMapper);
        registerSerialization();
    }

    @Test
    void handlesRoomIdentityAliasesAndVisibility() {
        assertThat(room.roomId()).isEqualTo(ROOM_ID);

        RoomAlias alias = RoomAlias.of("#lobby:matrix.example");
        transport.respond(200, "aliases");
        codec.registerDeserialization("aliases", new RoomAliasesResponse(List.of(alias)));
        assertThat(room.getAliases()).containsExactly(alias);
        assertRequest(Method.GET, "/_matrix/client/v3/rooms/%21room%3Amatrix.example/aliases", null);

        transport.respond(200, "ok");
        room.setAliasName(alias);
        assertRequest(Method.PUT, "/_matrix/client/v3/directory/room/%23lobby%3Amatrix.example", "room-id");
        room.deleteAlias(alias);
        assertRequest(Method.DELETE, "/_matrix/client/v3/directory/room/%23lobby%3Amatrix.example", null);

        codec.registerDeserialization("visibility", new VisibilityBody(Visibility.PUBLIC));
        transport.respond(200, "visibility");
        assertThat(room.getVisibility()).isEqualTo(Visibility.PUBLIC);
        assertRequest(Method.GET, "/_matrix/client/v3/directory/list/room/%21room%3Amatrix.example", null);

        transport.respond(200, "ok");
        room.setVisibility(Visibility.PRIVATE);
        assertRequest(Method.PUT, "/_matrix/client/v3/directory/list/room/%21room%3Amatrix.example", "visibility");

        assertThatNullPointerException().isThrownBy(() -> room.setAliasName(null));
        assertThatNullPointerException().isThrownBy(() -> room.deleteAlias(null));
    }

    @Test
    void sendsMembershipOperationsAndThreePidInvites() {
        transport.respond(200, "ok");
        room.invite(USER_ID, "welcome");
        assertRequest(Method.POST, "/_matrix/client/v3/rooms/%21room%3Amatrix.example/invite", "user-invite");
        room.invite(new Invite3pid("alice@example.org", "identity-token", "id.example.org", "email"));
        assertRequest(Method.POST, "/_matrix/client/v3/rooms/%21room%3Amatrix.example/invite", "invite-3pid");

        ThirdPartySigned signed = new ThirdPartySigned(USER_ID, USER_ID, Map.of(), "invite-token");
        room.join("joining", signed);
        assertRequest(Method.POST, "/_matrix/client/v3/rooms/%21room%3Amatrix.example/join", "join");
        room.forget();
        assertRequest(Method.POST, "/_matrix/client/v3/rooms/%21room%3Amatrix.example/forget", "{}");
        room.leave("leaving");
        assertRequest(Method.POST, "/_matrix/client/v3/rooms/%21room%3Amatrix.example/leave", "reason");
        room.kick(USER_ID, "remove");
        assertRequest(Method.POST, "/_matrix/client/v3/rooms/%21room%3Amatrix.example/kick", "kick");
        room.ban(USER_ID, "ban");
        assertRequest(Method.POST, "/_matrix/client/v3/rooms/%21room%3Amatrix.example/ban", "ban");
        room.unban(USER_ID, "pardon");
        assertRequest(Method.POST, "/_matrix/client/v3/rooms/%21room%3Amatrix.example/unban", "unban");
    }

    @Test
    void upgradesRoomAndUsesTheReplacementRoomHandle() {
        RoomId replacement = RoomId.of("!replacement:matrix.example");
        codec.registerDeserialization("replacement", new UpgradeRoomResponse(replacement));
        transport.respond(200, "replacement");

        RoomManagement upgraded = room.upgrade(List.of(USER_ID), "12");

        assertThat(upgraded.roomId()).isEqualTo(replacement);
        assertThat(upgraded).isInstanceOf(RoomManagementImpl.class);
        assertRequest(Method.POST, "/_matrix/client/v3/rooms/%21room%3Amatrix.example/upgrade", "upgrade");
        assertThatNullPointerException().isThrownBy(() -> room.upgrade(null, null));
    }

    @Test
    void retrievesEventsMembersAndStateContent() {
        ClientEvent event = event("m.room.name", "", Map.of("name", "lobby"));
        codec.registerDeserialization("event", event);
        transport.respond(200, "event");
        assertThat(room.getEvent(EVENT_ID)).isEqualTo(event);
        assertRequest(Method.GET, "/_matrix/client/v3/rooms/%21room%3Amatrix.example/event/%24event%3Amatrix.example",
                null);
        assertThatNullPointerException().isThrownBy(() -> room.getEvent(null));

        RoomMember member = new RoomMember(null, "Alice");
        codec.registerDeserialization("joined", new JoinedMembersResponse(Map.of(USER_ID, member)));
        transport.respond(200, "joined");
        assertThat(room.getJoinedMembers()).containsEntry(USER_ID, member);
        assertRequest(Method.GET, "/_matrix/client/v3/rooms/%21room%3Amatrix.example/joined_members", null);

        codec.registerDeserialization("members", new MembersResponse(List.of(event)));
        transport.respond(200, "members");
        assertThat(room.getMembers("page token", Membership.JOIN, Membership.LEAVE)).containsExactly(event);
        assertRequest(Method.GET,
                "/_matrix/client/v3/rooms/%21room%3Amatrix.example/members?at=page%20token&membership=join&not_membership=leave",
                null);

        codec.registerDeserialization("states", new ClientEvent[] { event });
        transport.respond(200, "states");
        assertThat(room.getStates()).containsExactly(event);
        assertThat(room.getStateEvent("m.room.name", "")).isEqualTo(event);
        assertRequest(Method.GET, "/_matrix/client/v3/rooms/%21room%3Amatrix.example/state", null);
        assertThatThrownBy(() -> room.getStateEvent("m.room.topic", "")).isInstanceOf(MatrixException.class)
                .hasMessageContaining("No state event found");

        Map<String, Object> stateJson = Map.of("name", "Mapped room");
        codec.registerDeserialization("state-json", stateJson);
        codec.registerSerialization(stateJson.getClass(), "mapped-state");
        codec.registerDeserialization("mapped-state", new TestStateContent("m.room.name"));
        transport.respond(200, "state-json");
        assertThat(room.getStateContent("m.room.name", "")).isInstanceOf(TestStateContent.class);
        assertRequest(Method.GET, "/_matrix/client/v3/rooms/%21room%3Amatrix.example/state/m.room.name/", null);
        assertThatNullPointerException().isThrownBy(() -> room.getStateContent(null, ""));
        assertThatNullPointerException().isThrownBy(() -> room.getStateContent("m.room.name", null));

        codec.registerDeserialization("raw-state", stateJson);
        codec.registerSerialization(stateJson.getClass(), "unknown-state");
        transport.respond(200, "raw-state");
        assertThat(room.getStateContent("org.example.state", "key").eventType()).isEqualTo("org.example.state");
    }

    @Test
    void paginatesAndRetrievesRoomSnapshots() {
        MessagesResponse messages = new MessagesResponse(List.of(), "end", "start", List.of());
        codec.registerDeserialization("messages", messages);
        transport.respond(200, "messages");
        assertThat(room.getMessages(Direction.BACKWARD, "{\"types\":[]}", "from token", 20, "to token"))
                .isEqualTo(messages);
        assertRequest(Method.GET,
                "/_matrix/client/v3/rooms/%21room%3Amatrix.example/messages?dir=b&from=from%20token&filter=%7B%22types%22%3A%5B%5D%7D&limit=20&to=to%20token",
                null);
        assertThatNullPointerException().isThrownBy(() -> room.getMessages(null, null, "from", null, null));
        assertThatNullPointerException().isThrownBy(() -> room.getMessages(Direction.FORWARD, null, null, null, null));

        TimestampToEventResponse timestamp = new TimestampToEventResponse(EVENT_ID, Instant.ofEpochMilli(1234));
        codec.registerDeserialization("timestamp", timestamp);
        transport.respond(200, "timestamp");
        assertThat(room.getClosestEventToTimestamp(Direction.FORWARD, Instant.ofEpochMilli(1234))).isEqualTo(timestamp);
        assertRequest(Method.GET, "/_matrix/client/v1/rooms/%21room%3Amatrix.example/timestamp_to_event?dir=f&ts=1234",
                null);
        assertThatNullPointerException().isThrownBy(() -> room.getClosestEventToTimestamp(null, Instant.EPOCH));
        assertThatNullPointerException().isThrownBy(() -> room.getClosestEventToTimestamp(Direction.FORWARD, null));

        InitialSyncResponse initialSync = new InitialSyncResponse(List.of(), Membership.JOIN, null, ROOM_ID, List.of(),
                Visibility.PUBLIC);
        codec.registerDeserialization("initial-sync", initialSync);
        transport.respond(200, "initial-sync");
        assertThat(room.initialSync()).isEqualTo(initialSync);
        assertRequest(Method.GET, "/_matrix/client/v3/rooms/%21room%3Amatrix.example/initialSync", null);

        EventContextResponse context = new EventContextResponse(null, null, List.of(), List.of(), null, List.of());
        codec.registerDeserialization("context", context);
        transport.respond(200, "context");
        assertThat(room.getEventContext(EVENT_ID, "filter", 5)).isEqualTo(context);
        assertRequest(Method.GET,
                "/_matrix/client/v3/rooms/%21room%3Amatrix.example/context/%24event%3Amatrix.example?filter=filter&limit=5",
                null);
    }

    @Test
    void sendsStateMessagesAndRedactions() {
        EventIdBody eventIdBody = new EventIdBody(EVENT_ID);
        codec.registerDeserialization("event-id", eventIdBody);
        transport.respond(200, "event-id");
        StateEventContent stateContent = new TestStateContent("m.room.name");
        assertThat(room.sendState("", stateContent)).isEqualTo(EVENT_ID);
        assertRequest(Method.PUT, "/_matrix/client/v3/rooms/%21room%3Amatrix.example/state/m.room.name/",
                "state-content");

        assertThat(room.sendMessage("transaction", new TextMessage("hello", null, null, null, null, null, Map.of())))
                .isEqualTo(EVENT_ID);
        assertRequest(Method.PUT, "/_matrix/client/v3/rooms/%21room%3Amatrix.example/send/m.room.message/transaction",
                "message-content");

        assertThat(room.sendRedaction("redact-txn", new Redaction("reason", EVENT_ID, Map.of()))).isEqualTo(EVENT_ID);
        assertRequest(Method.PUT, "/_matrix/client/v3/rooms/%21room%3Amatrix.example/send/m.room.redaction/redact-txn",
                "redaction-content");

        assertThat(room.redactEvent(EVENT_ID, "redact-existing", "because")).isEqualTo(EVENT_ID);
        assertRequest(Method.PUT,
                "/_matrix/client/v3/rooms/%21room%3Amatrix.example/redact/%24event%3Amatrix.example/redact-existing",
                "reason");

        assertThatNullPointerException().isThrownBy(() -> room.sendState("", null));
        assertThatNullPointerException().isThrownBy(() -> room.sendState(null, stateContent));
        assertThatNullPointerException().isThrownBy(() -> room.sendMessage("txn", null));
        assertThatNullPointerException().isThrownBy(
                () -> room.sendMessage(null, new TextMessage("hello", null, null, null, null, null, Map.of())));
        assertThatNullPointerException().isThrownBy(() -> room.sendRedaction("txn", null));
        assertThatNullPointerException()
                .isThrownBy(() -> room.sendRedaction(null, new Redaction("reason", EVENT_ID, Map.of())));
        assertThatNullPointerException().isThrownBy(() -> room.redactEvent(null, "txn", null));
        assertThatNullPointerException().isThrownBy(() -> room.redactEvent(EVENT_ID, null, null));
    }

    @Test
    void sendsCustomTimelineEvents() {
        codec.registerDeserialization("event-id", new EventIdBody(EVENT_ID));
        codec.registerSerialization(TestEventContent.class, "custom-content");
        transport.respond(200, "event-id");

        assertThat(room.sendEvent("txn", new TestEventContent("com.example.report"))).isEqualTo(EVENT_ID);
        assertRequest(Method.PUT, "/_matrix/client/v3/rooms/%21room%3Amatrix.example/send/com.example.report/txn",
                "custom-content");
        assertThat(codec.lastSerializationMode()).isEqualTo(JsonSerializationMode.CANONICAL_JSON);

        assertThatNullPointerException().isThrownBy(() -> room.sendEvent("txn", null));
        assertThatNullPointerException()
                .isThrownBy(() -> room.sendEvent(null, new TestEventContent("com.example.report")));
    }

    @Test
    void sendsTheRawContentOfAnUnknownEvent() {
        codec.registerDeserialization("event-id", new EventIdBody(EVENT_ID));
        Map<String, Object> content = Map.of("immediately", true);
        codec.registerSerialization(Map.class, "raw-content");
        transport.respond(200, "event-id");

        assertThat(room.sendEvent("txn", new UnknownEventContent("com.example.stop", content))).isEqualTo(EVENT_ID);
        assertRequest(Method.PUT, "/_matrix/client/v3/rooms/%21room%3Amatrix.example/send/com.example.stop/txn",
                "raw-content");
    }

    @Test
    void refusesStateContentsAsTimelineEvents() {
        TestStateContent content = new TestStateContent("m.room.name");

        assertThatIllegalArgumentException().isThrownBy(() -> room.sendEvent("txn", content));
        assertThat(transport.lastRequest).isNull();
    }

    @Test
    void reportsRoomAndEventIssues() {
        transport.respond(200, "ok");
        room.report("spam");
        assertRequest(Method.POST, "/_matrix/client/v3/rooms/%21room%3Amatrix.example/report", "report");
        room.report(EVENT_ID, "abuse");
        assertRequest(Method.POST, "/_matrix/client/v3/rooms/%21room%3Amatrix.example/report/%24event%3Amatrix.example",
                "report");
        assertThatNullPointerException().isThrownBy(() -> room.report((EventId) null, "reason"));
    }

    @Test
    @SuppressWarnings("java:S5961")
    void mapsEveryRequestFailureToAMatrixException() {
        codec.registerDeserialization("error", new ErrorBody("M_FORBIDDEN", "denied", null));
        transport.respond(403, "error");
        RoomAlias alias = RoomAlias.of("#lobby:matrix.example");
        ThirdPartySigned signed = new ThirdPartySigned(USER_ID, USER_ID, Map.of(), "token");
        Invite3pid invite3pid = new Invite3pid("alice@example.org", "token", "id.example.org", "email");
        Redaction redaction = new Redaction("reason", EVENT_ID, Map.of());

        assertFailure(() -> room.setAliasName(alias));
        assertFailure(() -> room.deleteAlias(alias));
        assertFailure(room::getAliases);
        assertFailure(() -> room.invite(USER_ID, "reason"));
        assertFailure(() -> room.invite(invite3pid));
        assertFailure(() -> room.join("reason", signed));
        assertFailure(room::forget);
        assertFailure(() -> room.leave("reason"));
        assertFailure(() -> room.kick(USER_ID, "reason"));
        assertFailure(() -> room.ban(USER_ID, "reason"));
        assertFailure(() -> room.unban(USER_ID, "reason"));
        assertFailure(room::getVisibility);
        assertFailure(() -> room.setVisibility(Visibility.PUBLIC));
        assertFailure(() -> room.upgrade(List.of(), "12"));
        assertFailure(() -> room.getEvent(EVENT_ID));
        assertFailure(room::getJoinedMembers);
        assertFailure(() -> room.getMembers(null, null, null));
        assertFailure(room::getStates);
        assertFailure(() -> room.getStateContent("m.room.name", ""));
        assertFailure(() -> room.getMessages(Direction.BACKWARD, null, "from", null, null));
        assertFailure(() -> room.getClosestEventToTimestamp(Direction.BACKWARD, Instant.EPOCH));
        assertFailure(room::initialSync);
        assertFailure(() -> room.sendState("", new TestStateContent("m.room.name")));
        assertFailure(() -> room.sendMessage("txn", new TextMessage("hello", null, null, null, null, null, Map.of())));
        assertFailure(() -> room.sendRedaction("txn", redaction));
        assertFailure(() -> room.sendEvent("txn", new UnknownEventContent("com.example.stop", Map.of())));
        assertFailure(() -> room.redactEvent(EVENT_ID, "txn", "reason"));
        assertFailure(() -> room.getEventContext(EVENT_ID, null, null));
        assertFailure(() -> room.report("reason"));
        assertFailure(() -> room.report(EVENT_ID, "reason"));
    }

    @Test
    void findsStateEventsAndReturnsUnknownStateContentWhenNoMappingExists() {
        ClientEvent event = event("m.room.name", "", Map.of("name", "lobby"));
        codec.registerDeserialization("states", new ClientEvent[] { event });
        transport.respond(200, "states");
        assertThat(room.getStateEvent("m.room.name", "")).isEqualTo(event);

        Map<String, Object> content = Map.of("unknown", true);
        codec.registerDeserialization("raw-content", content);
        codec.registerSerialization(content.getClass(), "unknown-content");
        transport.respond(200, "raw-content");
        assertThat(room.getStateContent("org.example.unknown", "key").eventType()).isEqualTo("org.example.unknown");
        assertThatNullPointerException().isThrownBy(() -> room.getStateEvent(null, ""));
        assertThatNullPointerException().isThrownBy(() -> room.getStateEvent("m.room.name", null));
    }

    private void assertFailure(Runnable operation) {
        assertThat(catchThrowable(operation::run)).isInstanceOf(MatrixException.class);
    }

    private void assertRequest(Method method, String path, String body) {
        Request request = transport.lastRequest;
        assertThat(request).isNotNull();
        assertThat(request.method()).isEqualTo(method);
        assertThat(request.url()).isEqualTo(URI.create("https://matrix.example" + path));
        assertThat(request.headers()).isEqualTo(AUTH_HEADERS);
        assertThat(request.body()).isEqualTo(body);
    }

    private static ClientEvent event(String type, String stateKey, Map<String, Object> content) {
        return new ClientEvent(content, EVENT_ID, Instant.EPOCH, null, ROOM_ID, USER_ID, stateKey, type, null);
    }

    private record TestEventContent(String eventType) implements EventContent {
    }

    private record TestStateContent(String eventType) implements StateEventContent {
    }

    private void registerSerialization() {
        codec.registerSerialization(RoomIdBody.class, "room-id");
        codec.registerSerialization(InviteUserRequest.class, "user-invite");
        codec.registerSerialization(Invite3pidRequest.class, "invite-3pid");
        codec.registerSerialization(JoinRoomRequest.class, "join");
        codec.registerSerialization(ReasonBody.class, "reason");
        codec.registerSerialization(KickRequest.class, "kick");
        codec.registerSerialization(BanRequest.class, "ban");
        codec.registerSerialization(UnbanRequest.class, "unban");
        codec.registerSerialization(VisibilityBody.class, "visibility");
        codec.registerSerialization(UpgradeRoomRequest.class, "upgrade");
        codec.registerSerialization(TestStateContent.class, "state-content");
        codec.registerSerialization(TextMessage.class, "message-content");
        codec.registerSerialization(Redaction.class, "redaction-content");
        codec.registerSerialization(ReportRequest.class, "report");
    }

    private static final class EventRegisterClassLoader extends ClassLoader {
        private static final String SERVICE = "META-INF/services/io.github.fherbreteau.matrix_client.model.events.EventRegister";
        private static final String PROVIDER = "io.github.fherbreteau.matrix_client.core.internal.RoomManagementImplTest$TestEventRegister";

        private EventRegisterClassLoader(ClassLoader parent) {
            super(parent);
        }

        @Override
        public Enumeration<URL> getResources(String name) throws IOException {
            if (!SERVICE.equals(name)) {
                return super.getResources(name);
            }
            URI serviceUri = URI.create("memory:///" + SERVICE);
            URL service = URL.of(serviceUri, new URLStreamHandler() {
                @Override
                protected URLConnection openConnection(URL url) {
                    return new URLConnection(url) {
                        @Override
                        public void connect() {
                            // Not used, as the connection is in-memory and does not require actual network access.
                        }

                        @Override
                        public InputStream getInputStream() {
                            return new ByteArrayInputStream(PROVIDER.getBytes(StandardCharsets.UTF_8));
                        }
                    };
                }
            });
            return Collections.enumeration(List.of(service));
        }
    }

    public static final class TestEventRegister implements EventRegister {
        @Override
        public void registerEvent(String type, Class<? extends EventContent> eventClass) {
            // Not needed for this test, as the EventMapperImpl is already configured in the setUp() method of the test
            // class.
        }

        @Override
        public void registerMessage(String type, String messageType, Class<? extends RoomMessage> messageClass) {
            // Not needed for this test, as the EventMapperImpl is already configured in the setUp() method of the test
            // class.
        }

        @Override
        public void registerEncrypted(String type, String encryptedType, Class<? extends Encrypted> encryptedClass) {
            // Not needed for this test, as the EventMapperImpl is already configured in the setUp() method of the test
            // class.
        }

        @Override
        public void registerVerification(String type, String verificationType,
                Class<? extends VerificationStart> verificationClass) {
            // Not needed for this test, as the EventMapperImpl is already configured in the setUp() method of the test
            // class.
        }
    }

    private static final class RecordingTransport implements Transport {
        private Response response = new Response(200, Map.of(), "ok");
        private Request lastRequest;

        private void respond(int status, String body) {
            response = new Response(status, Map.of(), body);
        }

        private void reset() {
            response = new Response(200, Map.of(), "ok");
            lastRequest = null;
        }

        @Override
        public Response execute(Request request) {
            lastRequest = request;
            return response;
        }

        @Override
        public CompletableFuture<Response> executeAsync(Request request) {
            return CompletableFuture.completedFuture(execute(request));
        }
    }
}
