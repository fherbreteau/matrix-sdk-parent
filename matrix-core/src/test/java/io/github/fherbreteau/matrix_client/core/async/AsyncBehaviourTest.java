package io.github.fherbreteau.matrix_client.core.async;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.net.URI;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Function;

import io.github.fherbreteau.matrix_client.core.JsonCodecTester;
import io.github.fherbreteau.matrix_client.core.auth.MatrixAuthentication;
import io.github.fherbreteau.matrix_client.core.exception.ForbiddenMatrixException;
import io.github.fherbreteau.matrix_client.core.exception.RoomUpgradeRequiredMatrixException;
import io.github.fherbreteau.matrix_client.core.internal.ApplicationServiceImpl;
import io.github.fherbreteau.matrix_client.core.internal.MatrixClientImpl;
import io.github.fherbreteau.matrix_client.core.internal.model.ErrorBody;
import io.github.fherbreteau.matrix_client.core.transport.Request;
import io.github.fherbreteau.matrix_client.core.transport.Response;
import io.github.fherbreteau.matrix_client.core.transport.StreamingRequest;
import io.github.fherbreteau.matrix_client.core.transport.StreamingResponse;
import io.github.fherbreteau.matrix_client.core.transport.Transport;
import io.github.fherbreteau.matrix_client.model.RoomId;
import io.github.fherbreteau.matrix_client.model.RoomIdOrAlias;
import io.github.fherbreteau.matrix_client.model.UserId;
import io.github.fherbreteau.matrix_client.model.discovery.VersionsResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class AsyncBehaviourTest {

    private static final URI BASE = URI.create("https://example.org");
    private static final RoomId ROOM = RoomId.of("!room:example.org");

    private final ScriptedTransport transport = new ScriptedTransport();
    private final JsonCodecTester codec = new JsonCodecTester();

    @BeforeEach
    void registerBodies() {
        codec.registerDeserialization(JsonCodecTester.SUPPORTED_VERSIONS,
                new VersionsResponse(Map.of(), List.of("v1.10", "v1.11")));
        codec.registerDeserialization("version-1", Map.of("room_version", "1"));
        codec.registerDeserialization("forbidden", new ErrorBody("M_FORBIDDEN", "denied", null));
        codec.registerDeserialization("unrecognized", new ErrorBody("M_UNRECOGNIZED", "unknown", null));
    }

    private AsyncMatrixClient client(MatrixAuthentication authentication) {
        return new MatrixClientImpl(BASE, false, codec, transport, (uri, json, http) -> authentication).async();
    }

    private AsyncMatrixClient client() {
        return client(new Authentication(true, () -> {
        }));
    }

    @Test
    @DisplayName("A knock on a room which does not support it is refused without sending it")
    void refusesKnockOnOldRoom() {
        transport.answers = request -> new Response(200, Map.of(), "version-1");

        CompletableFuture<AsyncRoomManagement> result = client().knockRoom(RoomIdOrAlias.of(ROOM.value()), null,
                List.of());

        assertThatThrownBy(() -> result.get(5, TimeUnit.SECONDS))
                .hasCauseInstanceOf(RoomUpgradeRequiredMatrixException.class);
        assertThat(transport.sent).extracting(request -> request.url().getPath())
                .noneMatch(path -> path.contains("/knock/"));
    }

    @Test
    @DisplayName("Cancelling a knock cancels the request reading the room version")
    void cancelsRoomVersionLookup() throws InterruptedException {
        AsyncMatrixClient client = client();
        transport.hang = true;

        CompletableFuture<AsyncRoomManagement> result = client.knockRoom(RoomIdOrAlias.of(ROOM.value()), null,
                List.of());
        assertThat(transport.started.await(5, TimeUnit.SECONDS)).isTrue();
        result.cancel(true);

        Cancellations.assertReaches(transport.pending.get());
        assertThat(transport.sent).hasSize(1);
    }

    @Test
    @DisplayName("The caller is not held by the first login, and dependents receive the failure itself")
    void doesNotWaitForLogin() throws Exception {
        CountDownLatch login = new CountDownLatch(1);
        AsyncMatrixClient client = client(new Authentication(false, () -> await(login)));
        transport.answers = request -> new Response(403, Map.of(), "forbidden");
        AtomicReference<Throwable> received = new AtomicReference<>();

        CompletableFuture<Void> result = client.logout().whenComplete((done, failure) -> received.set(failure));
        assertThat(result).isNotDone();
        login.countDown();

        assertThatThrownBy(() -> result.get(5, TimeUnit.SECONDS)).hasCauseInstanceOf(ForbiddenMatrixException.class);
        assertThat(received.get()).isInstanceOf(ForbiddenMatrixException.class);
    }

    @Test
    @DisplayName("Media falls back to the deprecated endpoint when the authenticated one is not recognized")
    void fallsBackToDeprecatedMedia() throws Exception {
        transport.answers = request -> request.url().getPath().contains("/client/v1/media/")
                ? new Response(404, Map.of(), "unrecognized")
                : new Response(200, Map.of(), "media");

        Response response = client().mediaManagement().download("example.org", "media", null).get(5, TimeUnit.SECONDS);

        assertThat(response.body()).isEqualTo("media");
        assertThat(transport.sent).hasSize(2);
    }

    @Test
    @DisplayName("Cancelling a download cancels the streaming request")
    void cancelsDownload() throws InterruptedException {
        var download = client().mediaManagement().downloadStream("example.org", "media", null, null);
        assertThat(transport.started.await(5, TimeUnit.SECONDS)).isTrue();

        download.cancel(true);

        Cancellations.assertReaches(transport.pendingStream.get());
    }

    @Test
    @DisplayName("Cancelling an application service login cancels the login request")
    void cancelsApplicationServiceLogin() throws InterruptedException {
        AsyncApplicationService service = new ApplicationServiceImpl(BASE, false, codec, transport, "as-token", false)
                .async();
        transport.sent.clear();
        transport.hang = true;

        CompletableFuture<AsyncMatrixClient> result = service.login(UserId.of("@bot:example.org"), null, null);
        assertThat(transport.started.await(5, TimeUnit.SECONDS)).isTrue();
        result.cancel(true);

        Cancellations.assertReaches(transport.pending.get());
    }

    private static void await(CountDownLatch latch) {
        try {
            if (!latch.await(5, TimeUnit.SECONDS)) {
                throw new IllegalStateException("Never released");
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private static final class Authentication implements MatrixAuthentication {

        private final Runnable login;
        private volatile boolean authenticated;

        private Authentication(boolean authenticated, Runnable login) {
            this.authenticated = authenticated;
            this.login = login;
        }

        @Override
        public boolean isAuthenticated() {
            return authenticated;
        }

        @Override
        public Map<String, String> buildAuthenticationHeaders(boolean required) {
            if (required && !authenticated) {
                login.run();
                authenticated = true;
            }
            return Map.of("Authorization", "Bearer token");
        }

        @Override
        public UserId userId() {
            return UserId.of("@alice:example.org");
        }
    }

    private static final class ScriptedTransport implements Transport {

        private final List<Request> sent = new CopyOnWriteArrayList<>();
        private final CountDownLatch started = new CountDownLatch(1);
        private final AtomicReference<CompletableFuture<Response>> pending = new AtomicReference<>();
        private final AtomicReference<CompletableFuture<StreamingResponse>> pendingStream = new AtomicReference<>();
        private volatile Function<Request, Response> answers = request -> new Response(200, Map.of(), "ok");
        private volatile boolean hang;

        @Override
        public Response execute(Request request) {
            if (request.url().getPath().endsWith("/_matrix/client/versions")) {
                return new Response(200, Map.of(), JsonCodecTester.SUPPORTED_VERSIONS);
            }
            sent.add(request);
            return answers.apply(request);
        }

        @Override
        public CompletableFuture<Response> executeAsync(Request request) {
            if (!hang) {
                return CompletableFuture.completedFuture(execute(request));
            }
            sent.add(request);
            CompletableFuture<Response> future = new CompletableFuture<>();
            pending.set(future);
            started.countDown();
            return future;
        }

        @Override
        public boolean supportsStreaming() {
            return true;
        }

        @Override
        public CompletableFuture<StreamingResponse> executeStreamingAsync(StreamingRequest request) {
            CompletableFuture<StreamingResponse> future = new CompletableFuture<>();
            pendingStream.set(future);
            started.countDown();
            return future;
        }
    }
}
