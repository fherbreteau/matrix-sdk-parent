package io.github.fherbreteau.matrix_client.core.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;

import java.net.URI;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;
import java.util.logging.Handler;
import java.util.logging.LogRecord;
import java.util.logging.Logger;
import java.util.logging.StreamHandler;
import java.util.stream.IntStream;

import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import io.github.fherbreteau.matrix_client.core.AccountManagement;
import io.github.fherbreteau.matrix_client.core.MatrixClient;
import io.github.fherbreteau.matrix_client.core.MatrixClientFactory;
import io.github.fherbreteau.matrix_client.core.RoomManagement;
import io.github.fherbreteau.matrix_client.core.UserDirectoryManagement;
import io.github.fherbreteau.matrix_client.core.UserManagement;
import io.github.fherbreteau.matrix_client.core.appservice.ApplicationService;
import io.github.fherbreteau.matrix_client.core.codec.JsonCodec;
import io.github.fherbreteau.matrix_client.core.codec.JsonSerializationMode;
import io.github.fherbreteau.matrix_client.core.exception.MatrixException;
import io.github.fherbreteau.matrix_client.core.exception.ResponseMatrixException;
import io.github.fherbreteau.matrix_client.core.exception.UnsupportedServerMatrixException;
import io.github.fherbreteau.matrix_client.core.internal.model.AppservicePingRequest;
import io.github.fherbreteau.matrix_client.core.internal.model.AppservicePingResponse;
import io.github.fherbreteau.matrix_client.core.internal.model.ErrorBody;
import io.github.fherbreteau.matrix_client.core.internal.model.EventIdBody;
import io.github.fherbreteau.matrix_client.core.internal.model.FilterIdBody;
import io.github.fherbreteau.matrix_client.core.internal.model.VisibilityBody;
import io.github.fherbreteau.matrix_client.core.transport.Request;
import io.github.fherbreteau.matrix_client.core.transport.Response;
import io.github.fherbreteau.matrix_client.core.transport.Transport;
import io.github.fherbreteau.matrix_client.model.DeviceId;
import io.github.fherbreteau.matrix_client.model.EventId;
import io.github.fherbreteau.matrix_client.model.RoomId;
import io.github.fherbreteau.matrix_client.model.UserId;
import io.github.fherbreteau.matrix_client.model.account.RegisterRequest;
import io.github.fherbreteau.matrix_client.model.account.RegisterResponse;
import io.github.fherbreteau.matrix_client.model.account.WhoAmIResponse;
import io.github.fherbreteau.matrix_client.model.auth.LoginRequest;
import io.github.fherbreteau.matrix_client.model.auth.LoginRequest.UserIdentifier;
import io.github.fherbreteau.matrix_client.model.auth.LoginResponse;
import io.github.fherbreteau.matrix_client.model.auth.RefreshResponse;
import io.github.fherbreteau.matrix_client.model.discovery.ServerDiscoveryInformation;
import io.github.fherbreteau.matrix_client.model.discovery.VersionsResponse;
import io.github.fherbreteau.matrix_client.model.events.message.TextMessage;
import io.github.fherbreteau.matrix_client.model.events.room.Redaction;
import io.github.fherbreteau.matrix_client.model.events.state.room.Name;
import io.github.fherbreteau.matrix_client.model.room.Visibility;
import io.github.fherbreteau.matrix_client.model.sync.SyncResponse;

class ApplicationServiceImplTest {

    private static final UserId ALICE = UserId.of("@_irc_alice:example.org");
    private static final String ALICE_QUERY = "user_id=%40_irc_alice%3Aexample.org";
    private static final RoomId ROOM = RoomId.of("!room:example.org");

    private final RecordingTransport transport = new RecordingTransport();
    private final StubCodec codec = new StubCodec();
    private ApplicationService appService;

    @BeforeEach
    void createApplicationService() {
        appService = MatrixClientFactory.factory("https://example.org").discover(true).jsonCodec(codec)
                .transport(transport).applicationService("secret");
    }

    @Test
    void discoversOnceAndReadsTheVersionsWithAndWithoutTheToken() {
        assertThat(transport.requests).extracting(request -> request.url().toString()).containsExactly(
                "https://example.org/.well-known/matrix/client", "https://hs.example.org/_matrix/client/versions",
                "https://hs.example.org/_matrix/client/versions");
        assertThat(transport.requests.get(1).headers()).isEmpty();
        assertThat(transport.requests.get(2).headers()).containsEntry("Authorization", "Bearer secret");
    }

    @Test
    void refusesAServerBelowTheMinimumVersion() {
        transport.belowMinimum = true;
        MatrixClientFactory factory = MatrixClientFactory.factory("https://example.org").jsonCodec(codec)
                .transport(transport);

        assertThatExceptionOfType(UnsupportedServerMatrixException.class)
                .isThrownBy(() -> factory.applicationService("secret")).withMessageContaining("v1.9");
    }

    @Test
    void createsClientsWithoutAnyRequest() {
        transport.requests.clear();

        appService.senderClient();
        appService.client(ALICE);
        appService.client(ALICE, DeviceId.of("ABC"));

        assertThat(transport.requests).isEmpty();
    }

    @Test
    void assertsTheUserAndDeviceOfTheClient() {
        transport.requests.clear();

        appService.client(ALICE, DeviceId.of("A&B")).getRoomById(ROOM).leave("bye");

        Request request = transport.requests.getFirst();
        assertThat(request.url()).hasToString("https://hs.example.org/_matrix/client/v3/rooms/"
                + "%21room%3Aexample.org/leave?" + ALICE_QUERY + "&device_id=A%26B");
        assertThat(request.headers()).containsEntry("Authorization", "Bearer secret");
    }

    @Test
    void actsAsTheSenderWithoutIdentityParameters() {
        transport.requests.clear();

        appService.senderClient().getRoomById(ROOM).leave();

        assertThat(transport.requests.getFirst().url().getRawQuery()).isNull();
    }

    @Test
    void readsTheUserOfTheSenderOnceWhenItIsNeeded() {
        transport.requests.clear();
        MatrixClient sender = appService.senderClient();

        sender.userDataManagement().removeRoomTag(ROOM, "m.favourite");
        sender.userDataManagement().removeRoomTag(ROOM, "m.lowpriority");

        assertThat(transport.requests).extracting(request -> request.url().getRawPath()).containsExactly(
                "/_matrix/client/v3/account/whoami",
                "/_matrix/client/v3/user/%40bot%3Aexample.org/rooms/%21room%3Aexample.org/tags/m.favourite",
                "/_matrix/client/v3/user/%40bot%3Aexample.org/rooms/%21room%3Aexample.org/tags/m.lowpriority");
    }

    @Test
    void refusesToSyncAsTheSender() {
        transport.requests.clear();
        MatrixClient sender = appService.senderClient();

        assertThatIllegalStateException().isThrownBy(sender::syncClient);
        assertThat(transport.requests).isEmpty();
    }

    @Test
    void syncsAsAVirtualUserOnAnyExecutor() {
        transport.requests.clear();

        appService.client(ALICE).syncClient().sync(null, null, null, "s1", 10, null).join();

        assertThat(transport.requests.getFirst().url().getRawQuery()).isEqualTo("since=s1&timeout=10&" + ALICE_QUERY);
    }

    @Test
    void refusesAccountManagementBeforeAnyRequest() {
        transport.requests.clear();
        for (MatrixClient client : List.of(appService.senderClient(), appService.client(ALICE))) {
            UserManagement users = client.userManagement();
            AccountManagement accounts = client.accountManagement();
            List<ThrowingCallable> calls = List.of(() -> users.changePassword(null, null, "pw"),
                    () -> users.resetPasswordForEmail("s", null, null, null, null, 1),
                    () -> users.resetPasswordForMsisdn("s", "FR", "1", null, null, null, 1),
                    () -> users.deactivateAccount(null, null, null), accounts::getThirdPartyIdentifiers,
                    () -> accounts.requestEmailValidationToken(null), () -> accounts.requestMsisdnValidationToken(null),
                    () -> accounts.addThirdPartyIdentifier(null), () -> accounts.bindThirdPartyIdentifier(null),
                    () -> accounts.deleteThirdPartyIdentifier(null), () -> accounts.unbindThirdPartyIdentifier(null));

            calls.forEach(call -> assertThatExceptionOfType(UnsupportedOperationException.class).isThrownBy(call));
        }
        assertThat(transport.requests).isEmpty();
    }

    @Test
    void refusesMutualRoomsBeforeAnyRequest() {
        transport.requests.clear();
        for (MatrixClient client : List.of(appService.senderClient(), appService.client(ALICE))) {
            UserDirectoryManagement directory = client.userDirectoryManagement();

            assertThatExceptionOfType(UnsupportedOperationException.class)
                    .isThrownBy(() -> directory.getMutualRooms(ALICE, null, null));
        }
        assertThat(transport.requests).isEmpty();
    }

    @Test
    void sendsTheTimestampOnSendAndStateOnly() {
        transport.requests.clear();
        RoomManagement room = appService.client(ALICE).getRoomById(ROOM);
        Instant time = Instant.ofEpochMilli(1234);

        timestamped(time).forEach(send -> send.accept(room));
        room.redactEvent(EventId.of("$e"), "t4", null);

        assertThat(transport.requests.subList(0, 4)).extracting(request -> request.url().getRawQuery())
                .containsOnly("ts=1234&" + ALICE_QUERY);
        assertThat(transport.requests.get(4).url().getRawQuery()).isEqualTo(ALICE_QUERY);
    }

    @Test
    void omitsAnAbsentTimestamp() {
        transport.requests.clear();
        RoomManagement room = appService.client(ALICE).getRoomById(ROOM);

        timestamped(null).forEach(send -> send.accept(room));

        assertThat(transport.requests).extracting(request -> request.url().getRawQuery()).containsOnly(ALICE_QUERY);
    }

    @Test
    void refusesATimestampFromARegularClientBeforeAnyRequest() throws Exception {
        RecordingTransport regular = new RecordingTransport();
        try (MatrixClient client = MatrixClientFactory.factory("https://example.org").jsonCodec(codec)
                .transport(regular).withAccessToken("@bot:example.org", "token").build()) {
            RoomManagement room = client.getRoomById(ROOM);
            regular.requests.clear();

            timestamped(Instant.EPOCH)
                    .forEach(send -> assertThatIllegalStateException().isThrownBy(() -> send.accept(room)));
            assertThat(regular.requests).isEmpty();

            room.leave();
            assertThat(regular.requests.getFirst().url().getRawQuery()).isNull();
        }
    }

    @Test
    void logsAUserInWithTheAsToken() {
        transport.requests.clear();

        appService.login(ALICE, DeviceId.of("DEV"), "Bridge");

        assertRequest("POST https://hs.example.org/_matrix/client/v3/login");
        assertThat(codec.serialized).containsExactly(new LoginRequest("m.login.application_service",
                new UserIdentifier(ALICE.value()), null, null, true, DeviceId.of("DEV"), "Bridge"));
    }

    @Test
    void givesARegularClientOfTheNewSession() {
        MatrixClient client = appService.login(ALICE, null, null);
        transport.requests.clear();

        client.getRoomById(ROOM).leave();
        client.syncClient().syncImmediate(null, null, null, null, null);

        assertThat(transport.requests)
                .allSatisfy(request -> assertThat(request.headers()).containsEntry("Authorization", "Bearer issued"))
                .extracting(request -> request.url().getRawQuery())
                .noneMatch(query -> query != null && query.contains("user_id"));
    }

    @Test
    void readsTheVersionsAgainForTheNewSessionOnly() {
        transport.requests.clear();

        MatrixClient client = appService.login(ALICE, null, null);

        assertThat(transport.requests).extracting(request -> request.url().getPath())
                .containsExactly("/_matrix/client/v3/login", "/_matrix/client/versions");
        assertThat(transport.requests.get(1).headers()).containsEntry("Authorization", "Bearer issued");
        assertThat(client.serverVersions().versions()).containsExactly("v1.18");
        assertThat(appService.senderClient().serverVersions().versions()).containsExactly("v1.17");
    }

    @Test
    void refreshesTheSessionOfALoggedInClient() {
        MatrixClient client = appService.login(ALICE, null, null);
        transport.requests.clear();
        transport.expired = true;

        client.getRoomById(ROOM).leave();

        assertThat(transport.requests).extracting(request -> request.url().getPath()).containsExactly(
                "/_matrix/client/v3/rooms/!room:example.org/leave", "/_matrix/client/v3/refresh",
                "/_matrix/client/v3/rooms/!room:example.org/leave");
        assertThat(transport.requests.getLast().headers()).containsEntry("Authorization", "Bearer renewed");
    }

    @Test
    void reportsARefusedTokenWhenTheSessionHasNoRefreshToken() {
        transport.withoutRefreshToken = true;
        MatrixClient client = appService.login(ALICE, null, null);
        RoomManagement room = client.getRoomById(ROOM);
        transport.requests.clear();
        transport.expired = true;

        assertThatExceptionOfType(MatrixException.class).isThrownBy(room::leave).returns("M_UNKNOWN_TOKEN",
                MatrixException::getCode);
        assertThat(transport.requests).extracting(request -> request.url().getPath())
                .containsExactly("/_matrix/client/v3/rooms/!room:example.org/leave");
    }

    @Test
    void reportsAServerWithoutLegacyAuthentication() {
        transport.failing = true;
        transport.error = "unsupported";

        assertThatExceptionOfType(ResponseMatrixException.class).isThrownBy(() -> appService.login(ALICE, null, null))
                .returns("M_APPSERVICE_LOGIN_UNSUPPORTED", MatrixException::getCode);
    }

    @Test
    void keepsItsTransportOpenWhenALoggedInClientIsClosed() throws Exception {
        ApplicationService owner = new ApplicationServiceImpl(URI.create("https://hs.example.org"), false, codec,
                transport, "secret", true);

        owner.login(ALICE, null, null).close();

        assertThat(transport.closed).isFalse();
    }

    @Test
    void registersAUserWithoutLoggingItIn() {
        transport.requests.clear();

        assertThat(appService.registerUser("_irc_alice")).isEqualTo(ALICE);

        assertRequest("POST https://hs.example.org/_matrix/client/v3/register");
        assertThat(codec.serialized).containsExactly(
                new RegisterRequest(null, null, true, null, null, null, "m.login.application_service", "_irc_alice"));
    }

    @Test
    void pingsTheApplicationService() {
        transport.requests.clear();

        assertThat(appService.ping("irc bridge", "t1")).isEqualTo(Duration.ofMillis(42));

        assertRequest("POST https://hs.example.org/_matrix/client/v1/appservice/irc%20bridge/ping");
        assertThat(codec.serialized).containsExactly(new AppservicePingRequest("t1"));
    }

    @Test
    void publishesARoomInTheDirectoryOfANetwork() {
        transport.requests.clear();

        appService.publishRoom("irc", ROOM, Visibility.PUBLIC);

        assertRequest("PUT https://hs.example.org/_matrix/client/v3/directory/list/appservice/irc/"
                + "%21room%3Aexample.org");
        assertThat(codec.serialized).containsExactly(new VisibilityBody(Visibility.PUBLIC));
    }

    @Test
    void reportsTheErrorOfTheHomeserver() {
        transport.failing = true;

        assertThatExceptionOfType(MatrixException.class).isThrownBy(() -> appService.registerUser("bob"))
                .returns("M_EXCLUSIVE", MatrixException::getCode);
        assertThatExceptionOfType(MatrixException.class).isThrownBy(() -> appService.ping("irc", null));
        assertThatExceptionOfType(MatrixException.class)
                .isThrownBy(() -> appService.publishRoom("irc", ROOM, Visibility.PRIVATE));
    }

    @Test
    void keepsIdentitiesApartAcrossThreads() {
        transport.requests.clear();
        try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
            IntStream.range(0, 200).mapToObj(index -> {
                RoomManagement room = appService.client(UserId.of("@u" + index + ":example.org")).getRoomById(ROOM);
                return CompletableFuture.runAsync(() -> room.leave("u" + index), executor);
            }).toList().forEach(CompletableFuture::join);
        }

        assertThat(transport.requests).hasSize(200).extracting(request -> request.url().getRawQuery())
                .doesNotHaveDuplicates();
    }

    @Test
    void closesTheTransportOnlyWhenItOwnsIt() throws Exception {
        appService.client(ALICE).close();
        appService.close();

        assertThat(transport.closed).isFalse();

        new ApplicationServiceImpl(URI.create("https://hs.example.org"), false, codec, transport, "secret", true)
                .close();
        assertThat(transport.closed).isTrue();
    }

    @Test
    void requiresATokenAndNoOtherAuthentication() {
        MatrixClientFactory factory = MatrixClientFactory.factory("https://example.org").jsonCodec(codec)
                .transport(transport);

        assertThatIllegalArgumentException().isThrownBy(() -> factory.applicationService(" "));
        assertThatIllegalArgumentException().isThrownBy(() -> factory.applicationService(null));
        factory.withAccessToken("@bot:example.org", "token");
        assertThatIllegalStateException().isThrownBy(() -> factory.applicationService("secret"));
    }

    @Test
    void readsTheVersionsOfAVirtualUserOnFirstNeedOnly() {
        transport.requests.clear();
        MatrixClient client = appService.client(ALICE, DeviceId.of("ABC"));

        client.profileManagement().deleteProfileKey(ALICE, "custom");
        assertThat(client.serverVersions().versions()).containsExactly("v1.19");
        assertThat(appService.client(ALICE).serverVersions().versions()).containsExactly("v1.19");

        assertThat(versionRequests()).singleElement().satisfies(request -> {
            assertThat(request.url().getRawQuery()).isEqualTo(ALICE_QUERY);
            assertThat(request.headers()).containsEntry("Authorization", "Bearer secret");
        });
        assertThat(appService.senderClient().serverVersions().versions()).containsExactly("v1.17");
    }

    @Test
    void readsTheVersionsOnceForConcurrentNeedsOfAUser() throws Exception {
        transport.requests.clear();
        transport.userVersionsGate = new CountDownLatch(1);
        try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
            List<CompletableFuture<VersionsResponse>> reads = IntStream.range(0, 50).mapToObj(
                    index -> CompletableFuture.supplyAsync(() -> appService.client(ALICE).serverVersions(), executor))
                    .toList();
            assertThat(transport.userVersionsRequested.await(10, TimeUnit.SECONDS)).isTrue();
            transport.userVersionsGate.countDown();

            assertThat(reads).hasSize(50).extracting(CompletableFuture::join)
                    .allSatisfy(versions -> assertThat(versions.versions()).containsExactly("v1.19"));
        }
        assertThat(versionRequests()).hasSize(1);
    }

    @Test
    void usesTheVersionsOfTheApplicationServiceWhenThoseOfAUserCannotBeRead() {
        MatrixClient client = appService.client(ALICE);
        transport.requests.clear();
        transport.failingUserVersions = true;

        List<String> warnings = new CopyOnWriteArrayList<>();
        Logger logger = Logger.getLogger(VirtualUserVersions.class.getName());
        Handler handler = new StreamHandler() {
            @Override
            public void publish(LogRecord logRecord) {
                warnings.add(logRecord.getLevel() + " " + logRecord.getMessage());
            }
        };
        logger.addHandler(handler);
        try {
            assertThat(client.serverVersions().versions()).containsExactly("v1.17");
        } finally {
            logger.removeHandler(handler);
        }
        assertThat(warnings).singleElement().asString().startsWith("WARNING ").contains(ALICE.value());
        transport.failingUserVersions = false;
        // A failure is not kept: the next need reads them again.
        assertThat(client.serverVersions().versions()).containsExactly("v1.19");
        assertThat(versionRequests()).hasSize(2);
    }

    @Test
    void evictsTheVersionsOfTheLeastRecentlyUsedUser() {
        VirtualUserVersions versions = new VirtualUserVersions(
                MatrixContext.create(URI.create("https://hs.example.org"), false, codec, transport), "secret");
        versions.of(ALICE);
        IntStream.range(0, VirtualUserVersions.CACHE_LIMIT)
                .forEach(index -> versions.of(UserId.of("@u" + index + ":example.org")));
        transport.requests.clear();

        versions.of(UserId.of("@u" + (VirtualUserVersions.CACHE_LIMIT - 1) + ":example.org"));
        assertThat(transport.requests).isEmpty();

        versions.of(ALICE);
        assertThat(versionRequests()).hasSize(1);
    }

    private List<Request> versionRequests() {
        return transport.requests.stream().filter(request -> request.url().getPath().endsWith("/versions")).toList();
    }

    private void assertRequest(String methodAndUrl) {
        Request request = transport.requests.getFirst();
        assertThat(request.method() + " " + request.url()).isEqualTo(methodAndUrl);
        assertThat(request.headers()).containsEntry("Authorization", "Bearer secret");
    }

    private static List<Consumer<RoomManagement>> timestamped(Instant time) {
        return List.of(room -> room.sendState("", new Name("name", null), time),
                room -> room.sendMessage("t1", new TextMessage("hi", null, null, null, null, null, null), time),
                room -> room.sendEvent("t2", new Redaction(null, null, null), time),
                room -> room.sendRedaction("t3", new Redaction(null, null, null), time));
    }

    private static final class RecordingTransport implements Transport {

        private final List<Request> requests = new CopyOnWriteArrayList<>();
        private volatile boolean failing;
        private volatile boolean closed;
        private volatile boolean expired;
        private volatile boolean withoutRefreshToken;
        private volatile String error = "exclusive";
        private volatile boolean failingUserVersions;
        private volatile boolean belowMinimum;
        private volatile CountDownLatch userVersionsGate;
        private final CountDownLatch userVersionsRequested = new CountDownLatch(1);

        @Override
        public Response execute(Request request) {
            requests.add(request);
            String path = request.url().getPath();
            if (path.endsWith("/.well-known/matrix/client")) {
                return ok("wellknown");
            }
            if (path.endsWith("/versions")) {
                if (request.url().getRawQuery() != null) {
                    return userVersions();
                }
                if (belowMinimum) {
                    return ok("versionsBelowTheMinimum");
                }
                boolean issued = "Bearer issued".equals(request.headers().get("Authorization"));
                return ok(issued ? "versionsOfTheSession" : "versions");
            }
            if (failing) {
                return new Response(400, Map.of(), error);
            }
            if (path.endsWith("/login")) {
                return ok(withoutRefreshToken ? "loginWithoutRefreshToken" : "login");
            }
            if (path.endsWith("/refresh")) {
                expired = false;
                return ok("refresh");
            }
            if (expired) {
                return new Response(401, Map.of(), "expired");
            }
            if (path.endsWith("/whoami")) {
                return ok("whoami");
            }
            if (path.endsWith("/register")) {
                return ok("register");
            }
            if (path.endsWith("/ping")) {
                return ok("ping");
            }
            return ok(path.endsWith("/sync") ? "sync" : "event");
        }

        private Response userVersions() {
            userVersionsRequested.countDown();
            CountDownLatch gate = userVersionsGate;
            if (gate != null) {
                try {
                    gate.await();
                } catch (InterruptedException interrupted) {
                    Thread.currentThread().interrupt();
                    throw new IllegalStateException(interrupted);
                }
            }
            return failingUserVersions ? new Response(403, Map.of(), "exclusive") : ok("versionsOfTheUser");
        }

        private static Response ok(String body) {
            return new Response(200, Map.of(), body);
        }

        @Override
        public CompletableFuture<Response> executeAsync(Request request) {
            return CompletableFuture.supplyAsync(() -> execute(request));
        }

        @Override
        public void close() {
            closed = true;
        }
    }

    private static final class StubCodec implements JsonCodec {

        private final List<Object> serialized = new CopyOnWriteArrayList<>();

        @Override
        public <T> T deserialize(String json, Class<T> type) {
            return type.cast(switch (json) {
            case "wellknown" -> new ServerDiscoveryInformation(
                    new ServerDiscoveryInformation.HomeServerInfo(URI.create("https://hs.example.org")), null, null);
            case "versions" -> new VersionsResponse(Map.of(), List.of("v1.17"));
            case "versionsBelowTheMinimum" -> new VersionsResponse(Map.of(), List.of("v1.9"));
            case "versionsOfTheUser" -> new VersionsResponse(Map.of(), List.of("v1.19"));
            case "versionsOfTheSession" -> new VersionsResponse(Map.of(), List.of("v1.18"));
            case "login" -> new LoginResponse("issued", ALICE, "refresh", null, DeviceId.of("DEV"), null, null);
            case "loginWithoutRefreshToken" ->
                new LoginResponse("issued", ALICE, null, null, DeviceId.of("DEV"), null, null);
            case "refresh" -> new RefreshResponse("renewed", null, null);
            case "unsupported" -> new ErrorBody("M_APPSERVICE_LOGIN_UNSUPPORTED", "no legacy API", null);
            case "expired" -> new ErrorBody("M_UNKNOWN_TOKEN", "expired", null);
            case "whoami" -> new WhoAmIResponse(null, null, UserId.of("@bot:example.org"));
            case "register" -> new RegisterResponse(null, null, null, null, null, ALICE);
            case "ping" -> new AppservicePingResponse(Duration.ofMillis(42));
            case "sync" -> new SyncResponse(null, null, null, null, "s2", null, null, null);
            case "exclusive" -> new ErrorBody("M_EXCLUSIVE", "exclusive", null);
            case "event" -> type == FilterIdBody.class ? new FilterIdBody("f") : new EventIdBody(EventId.of("$e"));
            default -> null;
            });
        }

        @Override
        public <T> String serialize(T value) {
            serialized.add(value);
            return "{}";
        }

        @Override
        public <T> String serialize(T value, JsonSerializationMode mode) {
            return serialize(value);
        }
    }
}
