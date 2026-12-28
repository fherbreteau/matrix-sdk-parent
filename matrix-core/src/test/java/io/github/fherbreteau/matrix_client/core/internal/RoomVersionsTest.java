package io.github.fherbreteau.matrix_client.core.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowableOfType;

import java.net.URI;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.Executors;
import java.util.logging.Handler;
import java.util.logging.Level;
import java.util.logging.LogRecord;
import java.util.logging.Logger;
import java.util.stream.IntStream;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import io.github.fherbreteau.matrix_client.core.JsonCodecTester;
import io.github.fherbreteau.matrix_client.core.MatrixClient;
import io.github.fherbreteau.matrix_client.core.RoomManagement;
import io.github.fherbreteau.matrix_client.core.auth.MatrixAuthenticationProvider;
import io.github.fherbreteau.matrix_client.core.exception.RoomUpgradeRequiredMatrixException;
import io.github.fherbreteau.matrix_client.core.exception.RoomUpgradeRequiredMatrixException.Feature;
import io.github.fherbreteau.matrix_client.core.internal.model.EventIdBody;
import io.github.fherbreteau.matrix_client.core.internal.model.ReasonBody;
import io.github.fherbreteau.matrix_client.core.internal.model.RoomIdBody;
import io.github.fherbreteau.matrix_client.core.internal.model.UpgradeRoomResponse;
import io.github.fherbreteau.matrix_client.core.transport.Method;
import io.github.fherbreteau.matrix_client.core.transport.Request;
import io.github.fherbreteau.matrix_client.core.transport.Response;
import io.github.fherbreteau.matrix_client.core.transport.Transport;
import io.github.fherbreteau.matrix_client.model.EventId;
import io.github.fherbreteau.matrix_client.model.RoomId;
import io.github.fherbreteau.matrix_client.model.RoomIdOrAlias;
import io.github.fherbreteau.matrix_client.model.UserId;
import io.github.fherbreteau.matrix_client.model.capabilities.CapabilitiesResponse;
import io.github.fherbreteau.matrix_client.model.discovery.VersionsResponse;
import io.github.fherbreteau.matrix_client.model.events.state.StateEventContent;
import io.github.fherbreteau.matrix_client.model.events.state.room.Create;
import io.github.fherbreteau.matrix_client.model.events.state.room.JoinRules;
import io.github.fherbreteau.matrix_client.model.events.state.room.JoinRules.JoinRule;
import io.github.fherbreteau.matrix_client.model.room.CreateRoomRequest;
import io.github.fherbreteau.matrix_client.model.room.UpgradeRoomRequest;

class RoomVersionsTest {

    private static final RoomId ROOM_ID = RoomId.of("!room:example.org");
    private static final List<UserId> CREATORS = List.of(UserId.of("@bob:example.org"));

    private final JsonCodecTester codec = new JsonCodecTester();
    private final List<String> requests = new CopyOnWriteArrayList<>();
    private final List<LogRecord> logs = new CopyOnWriteArrayList<>();
    private final Logger logger = Logger.getLogger(RoomVersions.class.getName());
    private final Handler handler = new Handler() {
        @Override
        public void publish(LogRecord logRecord) {
            logs.add(logRecord);
        }

        @Override
        public void flush() {
            // Nothing is buffered
        }

        @Override
        public void close() {
            // Nothing to release
        }
    };

    private Response createResponse = new Response(200, Map.of(), "create");
    private Response capabilitiesResponse = new Response(200, Map.of(), "capabilities");

    @BeforeEach
    void setUp() {
        logger.addHandler(handler);
        logger.setLevel(Level.ALL);
        codec.registerDeserialization("versions", new VersionsResponse(Map.of(), List.of("v1.16")));
        codec.registerDeserialization("event", new EventIdBody(new EventId("$event:example.org")));
        codec.registerDeserialization("room", new RoomIdBody(ROOM_ID));
        codec.registerDeserialization("upgraded", new UpgradeRoomResponse(RoomId.of("!new:example.org")));
        codec.registerSerialization(JoinRules.class, "{}");
        codec.registerSerialization(CreateRoomRequest.class, "{}");
        codec.registerSerialization(UpgradeRoomRequest.class, "{}");
        codec.registerSerialization(ReasonBody.class, "{}");
    }

    @AfterEach
    void tearDown() {
        logger.removeHandler(handler);
        logger.setLevel(null);
    }

    @Test
    @DisplayName("refuses a join rule below its threshold and sends it from the threshold on")
    void checksJoinRuleThresholds() {
        checkThreshold(JoinRule.KNOCK, "6", "7");
        checkThreshold(JoinRule.RESTRICTED, "7", "8");
        checkThreshold(JoinRule.KNOCK_RESTRICTED, "9", "10");
    }

    private void checkThreshold(JoinRule rule, String unsupported, String supported) {
        requests.clear();
        logs.clear();
        roomVersion(unsupported);
        RoomManagement room = client().getRoomById(ROOM_ID);
        JoinRules content = new JoinRules(null, rule, null);

        RoomUpgradeRequiredMatrixException refusal = catchThrowableOfType(RoomUpgradeRequiredMatrixException.class,
                () -> room.sendState("", content));

        assertThat(refusal.getCode()).isEqualTo("SDK_ROOM_UPGRADE_REQUIRED");
        assertThat(refusal.roomId()).isEqualTo(ROOM_ID);
        assertThat(refusal.roomVersion()).isEqualTo(unsupported);
        assertThat(refusal.feature().minimumRoomVersion()).isEqualTo(supported);
        assertThat(refusal.feature().supportedRoomVersions()).startsWith(supported).endsWith("12");
        assertThat(requests).containsExactly(createRequest());
        assertThat(logs)
                .anyMatch(log -> log.getLevel() == Level.WARNING && log.getMessage().contains("must be upgraded"));

        requests.clear();
        roomVersion(supported);
        client().getRoomById(ROOM_ID).sendState("", content);

        assertThat(requests).hasSize(2).last().asString().startsWith("PUT ");
    }

    @Test
    void doesNotReadTheVersionForARuleOfEveryRoomVersion() {
        RoomManagement room = client().getRoomById(ROOM_ID);

        for (JoinRule rule : List.of(JoinRule.PUBLIC, JoinRule.INVITE, JoinRule.PRIVATE)) {
            room.sendState("", new JoinRules(null, rule, null));
        }

        assertThat(requests).hasSize(3).allMatch(request -> request.startsWith("PUT "));
    }

    @Test
    void readsTheVersionOfARoomOnlyOnce() {
        roomVersion("10");
        MatrixClient client = client();
        JoinRules content = new JoinRules(null, JoinRule.KNOCK, null);

        client.getRoomById(ROOM_ID).sendState("", content);
        client.getRoomById(ROOM_ID).sendState("", content);

        assertThat(requests).filteredOn(createRequest()::equals).hasSize(1);
    }

    @Test
    void refusesFromConcurrentLookups() {
        roomVersion("6");
        RoomManagement room = client().getRoomById(ROOM_ID);
        JoinRules content = new JoinRules(null, JoinRule.KNOCK, null);

        try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
            var refusals = IntStream.range(0, 20)
                    .mapToObj(i -> CompletableFuture
                            .supplyAsync(() -> catchThrowableOfType(RoomUpgradeRequiredMatrixException.class,
                                    () -> room.sendState("", content)), executor))
                    .toList();
            assertThat(refusals).hasSize(20).allSatisfy(refusal -> assertThat(refusal.get()).isNotNull());
        }

        assertThat(requests).containsOnly(createRequest());
    }

    @Test
    void sendsWhenTheVersionIsNotReadableAndDoesNotCacheThat() {
        createResponse = new Response(403, Map.of(), "forbidden");
        RoomManagement room = client().getRoomById(ROOM_ID);
        JoinRules content = new JoinRules(null, JoinRule.KNOCK, null);

        room.sendState("", content);
        room.sendState("", content);

        assertThat(requests).filteredOn(createRequest()::equals).hasSize(2);
        assertThat(requests).filteredOn(request -> request.startsWith("PUT ")).hasSize(2);
        assertThat(logs).filteredOn(log -> log.getMessage().startsWith("Unknown room version")).hasSize(2);
    }

    @Test
    void sendsForAnUnknownRoomVersion() {
        UnknownValues.forgetAll();
        Logger values = Logger.getLogger(UnknownValues.class.getName());
        values.addHandler(handler);
        values.setLevel(Level.ALL);
        roomVersion("org.matrix.hydra.11");

        client().getRoomById(ROOM_ID).sendState("", new JoinRules(null, JoinRule.KNOCK_RESTRICTED, null));

        assertThat(requests).last().asString().startsWith("PUT ");
        assertThat(logs).anyMatch(
                log -> log.getParameters() != null && List.of(log.getParameters()).contains("org.matrix.hydra.11"));
        values.removeHandler(handler);
        values.setLevel(null);
    }

    @Test
    void readsAnAbsentRoomVersionAsVersionOne() {
        codec.registerDeserialization("create", Map.of("creator", "@alice:example.org", "m.federate", true));
        RoomManagement room = client().getRoomById(ROOM_ID);
        JoinRules content = new JoinRules(null, JoinRule.KNOCK, null);

        assertThat(catchThrowableOfType(RoomUpgradeRequiredMatrixException.class, () -> room.sendState("", content))
                .roomVersion()).isEqualTo("1");
    }

    @Test
    void doesNotTakeARedactedCreateContentForVersionOne() {
        codec.registerDeserialization("create", Map.of("creator", "@alice:example.org"));

        client().getRoomById(ROOM_ID).sendState("", new JoinRules(null, JoinRule.KNOCK, null));

        assertThat(requests).last().asString().startsWith("PUT ");
    }

    @Test
    void doesNotCheckRawContent() {
        roomVersion("6");
        StateEventContent raw = new RawJoinRules();
        codec.registerSerialization(RawJoinRules.class, "{}");

        client().getRoomById(ROOM_ID).sendState("", raw);

        assertThat(requests).hasSize(1).first().asString().startsWith("PUT ");
    }

    @Test
    void checksAKnockByRoomIdButNotByAlias() {
        roomVersion("6");
        MatrixClient client = client();

        assertThat(catchThrowableOfType(RoomUpgradeRequiredMatrixException.class,
                () -> client.knockRoom(RoomIdOrAlias.of(ROOM_ID.value()), null, null)).feature())
                .isEqualTo(Feature.KNOCKING);
        assertThat(requests).containsExactly(createRequest());

        requests.clear();
        client.knockRoom(RoomIdOrAlias.of("#room:example.org"), null, null);

        assertThat(requests).hasSize(1).first().asString().startsWith("POST /_matrix/client/v3/knock/");
    }

    @Test
    void refusesAdditionalCreatorsOnCreationForAnOlderVersion() {
        MatrixClient client = client();
        CreateRoomRequest request = creation(CREATORS, "11");

        RoomUpgradeRequiredMatrixException refusal = catchThrowableOfType(RoomUpgradeRequiredMatrixException.class,
                () -> client.createRoom(request));

        assertThat(refusal.roomId()).isNull();
        assertThat(refusal.feature()).isEqualTo(Feature.ADDITIONAL_CREATORS);
        assertThat(requests).isEmpty();
    }

    @Test
    void usesTheDefaultRoomVersionOfTheServer() {
        defaultRoomVersion("11");
        MatrixClient client = client();
        CreateRoomRequest request = creation(CREATORS, null);

        assertThat(catchThrowableOfType(RoomUpgradeRequiredMatrixException.class, () -> client.createRoom(request))
                .roomVersion()).isEqualTo("11");
        assertThat(requests).containsExactly("GET /_matrix/client/v3/capabilities");

        requests.clear();
        defaultRoomVersion("12");
        client.createRoom(request);

        assertThat(requests).containsExactly("GET /_matrix/client/v3/capabilities",
                "POST /_matrix/client/v3/createRoom");
    }

    @Test
    void sendsACreationWhenTheDefaultRoomVersionCannotBeRead() {
        capabilitiesResponse = new Response(500, Map.of(), "error");

        client().createRoom(creation(CREATORS, null));

        assertThat(requests).containsExactly("GET /_matrix/client/v3/capabilities",
                "POST /_matrix/client/v3/createRoom");
        assertThat(logs).anyMatch(log -> log.getMessage().startsWith("Unknown room version"));
    }

    @Test
    void evictsTheLeastRecentlyUsedRoomBeyondTheLimit() {
        roomVersion("10");
        RoomVersions versions = new RoomVersions(URI.create("https://matrix.example"), transport(), codec,
                MatrixAuthenticationProvider.withFixedToken("@alice:example.org", "token")
                        .create(URI.create("https://matrix.example"), codec, transport()));
        IntStream.rangeClosed(0, RoomVersions.CACHE_LIMIT)
                .forEach(i -> versions.remember(RoomId.of("!" + i + ":example.org"), "10"));

        versions.require(RoomId.of("!1:example.org"), Feature.KNOCKING);
        assertThat(requests).isEmpty();

        versions.require(RoomId.of("!0:example.org"), Feature.KNOCKING);
        assertThat(requests).containsExactly("GET /_matrix/client/v3/rooms/!0:example.org/state/m.room.create");
    }

    private void defaultRoomVersion(String version) {
        codec.registerDeserialization("capabilities",
                new CapabilitiesResponse(new CapabilitiesResponse.Capabilities(null, null, null, null, null, null,
                        new CapabilitiesResponse.Capabilities.RoomVersionsCapability(Map.of(), version), null, null,
                        null)));
    }

    @Test
    void ignoresAnEmptyListOfAdditionalCreators() {
        client().createRoom(creation(List.of(), "1"));

        assertThat(requests).containsExactly("POST /_matrix/client/v3/createRoom");
    }

    @Test
    void checksAdditionalCreatorsAgainstTheNewVersionOfAnUpgrade() {
        RoomManagement room = client().getRoomById(ROOM_ID);

        assertThat(catchThrowableOfType(RoomUpgradeRequiredMatrixException.class, () -> room.upgrade(CREATORS, "11")))
                .isNotNull();
        assertThat(requests).isEmpty();

        room.upgrade(CREATORS, "org.example.next");
        room.upgrade(null, "11");

        assertThat(requests).containsOnly("POST /_matrix/client/v3/rooms/!room:example.org/upgrade").hasSize(2);
    }

    @Test
    void remembersTheVersionOfARoomItCreatedOrUpgraded() {
        MatrixClient client = client();
        RoomManagement created = client.createRoom(creation(List.of(), "6"));
        RoomManagement upgraded = created.upgrade(null, "7");
        requests.clear();

        assertThat(catchThrowableOfType(RoomUpgradeRequiredMatrixException.class,
                () -> created.sendState("", new JoinRules(null, JoinRule.KNOCK, null)))).isNotNull();
        upgraded.sendState("", new JoinRules(null, JoinRule.KNOCK, null));

        assertThat(requests).hasSize(1).first().asString().startsWith("PUT ");
    }

    private static CreateRoomRequest creation(List<UserId> creators, String version) {
        Create content = new Create(creators, null, null, null, null, null, null);
        return new CreateRoomRequest(content, null, null, null, null, null, null, null, null, version, null, null);
    }

    private void roomVersion(String version) {
        codec.registerDeserialization("create", Map.of("room_version", version));
    }

    private static String createRequest() {
        return "GET /_matrix/client/v3/rooms/!room:example.org/state/m.room.create";
    }

    private MatrixClient client() {
        return new MatrixClientImpl(URI.create("https://matrix.example"), false, codec, transport(),
                MatrixAuthenticationProvider.withFixedToken("@alice:example.org", "token"));
    }

    private Transport transport() {
        return new Transport() {
            @Override
            public Response execute(Request request) {
                String path = request.url().getPath();
                if (path.endsWith("/versions")) {
                    return new Response(200, Map.of(), "versions");
                }
                requests.add(request.method() + " " + path);
                if (request.method() == Method.PUT) {
                    return new Response(200, Map.of(), "event");
                }
                if (path.endsWith("/state/m.room.create")) {
                    return createResponse;
                }
                if (path.endsWith("/capabilities")) {
                    return capabilitiesResponse;
                }
                return new Response(200, Map.of(), path.endsWith("/upgrade") ? "upgraded" : "room");
            }

            @Override
            public CompletableFuture<Response> executeAsync(Request request) {
                return CompletableFuture.completedFuture(execute(request));
            }
        };
    }

    private record RawJoinRules() implements StateEventContent {
        @Override
        public String eventType() {
            return JoinRules.TYPE;
        }
    }
}
