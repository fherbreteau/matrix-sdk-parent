package io.github.fherbreteau.matrix_client.core.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.awaitility.Awaitility.await;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.net.URI;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.stream.IntStream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import io.github.fherbreteau.matrix_client.core.JsonCodecTester;
import io.github.fherbreteau.matrix_client.core.MatrixClient;
import io.github.fherbreteau.matrix_client.core.MatrixClientFactory;
import io.github.fherbreteau.matrix_client.core.RetryPolicy;
import io.github.fherbreteau.matrix_client.core.appservice.ApplicationService;
import io.github.fherbreteau.matrix_client.core.exception.CodecMatrixException;
import io.github.fherbreteau.matrix_client.core.exception.RateLimitMatrixException;
import io.github.fherbreteau.matrix_client.core.internal.model.ErrorBody;
import io.github.fherbreteau.matrix_client.core.transport.Method;
import io.github.fherbreteau.matrix_client.core.transport.Request;
import io.github.fherbreteau.matrix_client.core.transport.Response;
import io.github.fherbreteau.matrix_client.core.transport.StreamingRequest;
import io.github.fherbreteau.matrix_client.core.transport.StreamingResponse;
import io.github.fherbreteau.matrix_client.core.transport.Transport;
import io.github.fherbreteau.matrix_client.model.DeviceId;
import io.github.fherbreteau.matrix_client.model.UserId;
import io.github.fherbreteau.matrix_client.model.auth.LoginResponse;
import io.github.fherbreteau.matrix_client.model.auth.RefreshResponse;
import io.github.fherbreteau.matrix_client.model.sync.SyncResponse;

@Timeout(30)
class RetryingTransportTest {

    private static final RetryPolicy POLICY = RetryPolicy.of(3, Duration.ofMinutes(5));

    private final JsonCodecTester codec = new JsonCodecTester();
    private final ScriptedTransport transport = new ScriptedTransport();

    @BeforeEach
    void registerBodies() {
        codec.registerDeserialization("limited", new ErrorBody("M_LIMIT_EXCEEDED", "Slow down", 20L));
        codec.registerDeserialization("limited-long", new ErrorBody("M_LIMIT_EXCEEDED", "Slow down", 60_000L));
        codec.registerDeserialization("limited-no-delay", new ErrorBody("M_LIMIT_EXCEEDED", "Slow down", null));
        codec.registerDeserialization("limited-negative", new ErrorBody("M_LIMIT_EXCEEDED", "Slow down", -1L));
        codec.registerDeserialization("unknown-token", new ErrorBody("M_UNKNOWN_TOKEN", "Expired", null));
        codec.registerDeserialization("sync", new SyncResponse(null, null, null, null, "s1", null, null, null));
    }

    private MatrixClientFactory factory() {
        return MatrixClientFactory.factory("https://example.org").jsonCodec(codec).transport(transport);
    }

    private MatrixClient client(RetryPolicy policy) {
        MatrixClient client = factory().withAccessToken("@alice:example.org", "token").retryPolicy(policy).build();
        transport.requests.clear();
        return client;
    }

    // A client logged in with a password, so that its requests go through the token refresh.
    private MatrixClient loginClient() {
        codec.registerDeserialization("login", new LoginResponse("old-token", UserId.of("@alice:example.org"),
                "refresh-token", null, DeviceId.of("DEVICE"), null, null));
        codec.registerDeserialization("refresh", new RefreshResponse("new-token", null, "new-refresh-token"));
        codec.registerSerialization(Object.class, "request");
        MatrixClient client = factory().withUsernamePassword("alice", "password", true).retryPolicy(POLICY).build();
        transport.script(ok("login"), ok(JsonCodecTester.SUPPORTED_VERSIONS), ok("sync"));
        client.syncClient().syncImmediate(null, null, null, null, null);
        transport.requests.clear();
        return client;
    }

    private static Response limited(String body) {
        return new Response(429, Map.of(), body);
    }

    private static Response ok(String body) {
        return new Response(200, Map.of(), body);
    }

    @Test
    void waitsForTheDelayAndSendsTheSameRequestAgain() {
        MatrixClient client = client(POLICY);
        transport.script(limited("limited"), ok(JsonCodecTester.SUPPORTED_VERSIONS));

        long start = System.nanoTime();
        assertThat(client.getVersions().versions()).containsExactly("v1.10");

        assertThat(Duration.ofNanos(System.nanoTime() - start)).isGreaterThanOrEqualTo(Duration.ofMillis(20));
        assertThat(transport.requests).hasSize(2);
        assertThat(transport.requests.get(1)).isEqualTo(transport.requests.get(0));
    }

    @Test
    void doesNotRetryWithoutAPolicy() {
        MatrixClient client = client(null);
        transport.script(limited("limited"));

        assertThatExceptionOfType(RateLimitMatrixException.class).isThrownBy(client::getVersions);
        assertThat(transport.requests).hasSize(1);
    }

    @Test
    void reportsTheErrorAfterTheLastAttempt() {
        MatrixClient client = client(POLICY);
        transport.script(limited("limited"), limited("limited"), limited("limited"));

        assertThatExceptionOfType(RateLimitMatrixException.class).isThrownBy(client::getVersions);
        assertThat(transport.requests).hasSize(3);
    }

    @Test
    void doesNotWaitForADelayBeyondTheBound() {
        MatrixClient client = client(RetryPolicy.of(3, Duration.ofSeconds(1)));
        transport.script(limited("limited-long"));

        assertThatExceptionOfType(RateLimitMatrixException.class).isThrownBy(client::getVersions)
                .satisfies(failure -> assertThat(failure.retryAfterMs()).isEqualTo(60_000L));
        assertThat(transport.requests).hasSize(1);
    }

    @Test
    void backsOffWhenTheServerGivesNoDelay() {
        MatrixClient client = client(RetryPolicy.of(3, Duration.ofMillis(30)));
        transport.script(limited("limited-no-delay"), limited("not-a-matrix-body"),
                ok(JsonCodecTester.SUPPORTED_VERSIONS));

        long start = System.nanoTime();
        client.getVersions();

        assertThat(Duration.ofNanos(System.nanoTime() - start)).isGreaterThanOrEqualTo(Duration.ofMillis(60));
        assertThat(transport.requests).hasSize(3);
    }

    @Test
    void doublesTheDelayUpToTheBoundWhenTheServerGivesNone() {
        Duration bound = Duration.ofSeconds(5);

        assertThat(IntStream.rangeClosed(1, 5).mapToObj(attempt -> RetryingTransport.backoff(attempt, bound)))
                .containsExactly(Duration.ofSeconds(1), Duration.ofSeconds(2), Duration.ofSeconds(4), bound, bound);
        assertThat(RetryingTransport.backoff(Integer.MAX_VALUE, bound)).isEqualTo(bound);
    }

    @Test
    void waitsForTheDelayOfTheRetryAfterHeader() {
        MatrixClient client = client(POLICY);
        transport.script(new Response(429, Map.of("Retry-After", "1"), "limited-no-delay"),
                ok(JsonCodecTester.SUPPORTED_VERSIONS));

        long start = System.nanoTime();
        client.getVersions();

        assertThat(Duration.ofNanos(System.nanoTime() - start)).isGreaterThanOrEqualTo(Duration.ofSeconds(1));
        assertThat(transport.requests).hasSize(2);
    }

    @Test
    void reportsAnInvalidDelayWithoutRetrying() {
        MatrixClient client = client(POLICY);
        transport.script(limited("limited-negative"));

        assertThatExceptionOfType(CodecMatrixException.class).isThrownBy(client::getVersions);
        assertThat(transport.requests).hasSize(1);
    }

    @Test
    void retriesTheRequestsSentWhileBuildingTheClient() {
        transport.script(limited("limited"), ok(JsonCodecTester.SUPPORTED_VERSIONS),
                ok(JsonCodecTester.SUPPORTED_VERSIONS));

        factory().withAccessToken("@alice:example.org", "token").retryPolicy(POLICY).build();

        assertThat(transport.requests).hasSizeGreaterThan(1);
    }

    @Test
    void retriesAsynchronousRequests() throws Exception {
        MatrixClient client = client(POLICY);
        transport.script(limited("limited"), ok("sync"));

        SyncResponse response = client.syncClient().sync(null, null, null, null, 0, null).get(10, TimeUnit.SECONDS);

        assertThat(response.nextBatch()).isEqualTo("s1");
        assertThat(transport.requests).hasSize(2);
    }

    @Test
    void reportsTheAsynchronousErrorAfterTheLastAttempt() {
        MatrixClient client = client(POLICY);
        transport.script(limited("limited"), limited("limited"), limited("limited"));

        CompletableFuture<SyncResponse> result = client.syncClient().sync(null, null, null, null, 0, null);

        assertThatExceptionOfType(ExecutionException.class).isThrownBy(() -> result.get(10, TimeUnit.SECONDS))
                .withCauseInstanceOf(RateLimitMatrixException.class);
        assertThat(transport.requests).hasSize(3);
    }

    @Test
    void sendsNothingMoreWhenCancelledDuringTheDelay() {
        MatrixClient client = client(POLICY);
        transport.script(limited("limited"), ok("sync"));

        CompletableFuture<SyncResponse> result = client.syncClient().sync(null, null, null, null, 0, null);
        result.cancel(true);
        await().atMost(1, TimeUnit.SECONDS).until(result::isCancelled);

        assertThat(transport.requests).hasSize(1);
    }

    @Test
    void sendsNothingMoreWhenALoginClientIsCancelledDuringTheDelay() {
        MatrixClient client = loginClient();
        transport.script(limited("limited"), ok("sync"));

        CompletableFuture<SyncResponse> result = client.syncClient().sync(null, null, null, null, 0, null);
        result.cancel(true);
        await().atMost(1, TimeUnit.SECONDS).until(result::isCancelled);

        assertThat(transport.requests).hasSize(1);
    }

    @Test
    void sendsNothingMoreWhenCancelledDuringADelayFollowingARefresh() {
        MatrixClient client = loginClient();
        transport.script(new Response(401, Map.of(), "unknown-token"), ok("refresh"), limited("limited"), ok("sync"));

        CompletableFuture<SyncResponse> result = client.syncClient().sync(null, null, null, null, 0, null);
        result.cancel(true);
        await().atMost(1, TimeUnit.SECONDS).until(result::isCancelled);

        assertThat(transport.requests).extracting(request -> request.url().getPath())
                .containsExactly("/_matrix/client/v3/sync", "/_matrix/client/v3/refresh", "/_matrix/client/v3/sync");
    }

    @Test
    void cancelsTheRequestInFlight() {
        MatrixClient client = client(POLICY);
        CompletableFuture<Response> pending = new CompletableFuture<>();
        transport.pending = pending;

        client.syncClient().sync(null, null, null, null, 0, null).cancel(true);

        assertThat(pending).isCancelled();
    }

    @Test
    void endsAPendingDelayWhenTheClientIsClosed() throws Exception {
        MatrixClient client = client(POLICY);
        transport.script(limited("limited-long"));
        CompletableFuture<SyncResponse> result = client.syncClient().sync(null, null, null, null, 0, null);

        client.close();

        assertThatExceptionOfType(ExecutionException.class).isThrownBy(() -> result.get(10, TimeUnit.SECONDS))
                .withCauseInstanceOf(RateLimitMatrixException.class);
        assertThat(transport.requests).hasSize(1);
    }

    @Test
    void endsABlockingDelayWhenTheClientIsClosed() throws Exception {
        MatrixClient client = client(POLICY);
        transport.script(limited("limited-long"));
        CompletableFuture<Object> result = CompletableFuture.supplyAsync(client::getVersions);
        assertThatExceptionOfType(TimeoutException.class).isThrownBy(() -> result.get(200, TimeUnit.MILLISECONDS));

        client.close();

        assertThatExceptionOfType(ExecutionException.class).isThrownBy(() -> result.get(10, TimeUnit.SECONDS))
                .withCauseInstanceOf(RateLimitMatrixException.class);
        assertThat(transport.requests).hasSize(1);
    }

    @Test
    void stopsWaitingWhenTheThreadIsInterrupted() {
        MatrixClient client = client(POLICY);
        transport.script(limited("limited-long"));
        Thread.currentThread().interrupt();

        assertThatExceptionOfType(RateLimitMatrixException.class).isThrownBy(client::getVersions);
        assertThat(Thread.interrupted()).isTrue();
        assertThat(transport.requests).hasSize(1);
    }

    @Test
    void sendsAOneShotBodyOnce() {
        try (Transport retrying = new RetryingTransport(transport, codec, POLICY)) {
            StreamingRequest request = new StreamingRequest(Method.POST, URI.create("https://example.org/upload"),
                    Map.of(), new ByteArrayInputStream(new byte[] { 1 }), 1);

            assertThat(retrying.executeStreaming(request).statusCode()).isEqualTo(429);
            assertThat(retrying.executeStreamingAsync(request).join().statusCode()).isEqualTo(429);
            assertThat(retrying.supportsStreaming()).isTrue();
            assertThat(transport.streamed).hasSize(2);
        }
    }

    @Test
    void sendsTheRefreshedTokenAfterARateLimit() {
        MatrixClient client = loginClient();
        transport.script(new Response(401, Map.of(), "unknown-token"), ok("refresh"), limited("limited"), ok("sync"));

        client.syncClient().syncImmediate(null, null, null, null, null);

        List<Request> syncs = transport.requests.stream().filter(request -> request.url().getPath().endsWith("/sync"))
                .toList();
        assertThat(syncs).extracting(request -> request.headers().get("Authorization"))
                .containsExactly("Bearer old-token", "Bearer new-token", "Bearer new-token");
    }

    @Test
    void retriesVirtualUserRequestsWithTheSameIdentity() {
        ApplicationService appService = factory().retryPolicy(POLICY).applicationService("secret");
        transport.requests.clear();
        transport.script(limited("limited"), ok("sync"));

        appService.client(UserId.of("@_irc_alice:example.org")).syncClient().syncImmediate(null, null, null, null,
                null);

        assertThat(transport.requests).hasSize(2).allSatisfy(
                request -> assertThat(request.url().getRawQuery()).contains("user_id=%40_irc_alice%3Aexample.org"));
    }

    @Test
    void endsAPendingDelayWhenTheApplicationServiceIsClosed() throws Exception {
        ApplicationService appService = factory().retryPolicy(POLICY).applicationService("secret");
        MatrixClient virtualUser = appService.client(UserId.of("@_irc_alice:example.org"));
        transport.requests.clear();
        transport.script(limited("limited-long"));
        CompletableFuture<SyncResponse> result = virtualUser.syncClient().sync(null, null, null, null, 0, null);
        virtualUser.close();
        assertThat(result).isNotDone();

        appService.close();

        assertThatExceptionOfType(ExecutionException.class).isThrownBy(() -> result.get(10, TimeUnit.SECONDS))
                .withCauseInstanceOf(RateLimitMatrixException.class);
    }

    // Answers with the scripted responses in order, then with the supported versions.
    private static final class ScriptedTransport implements Transport {

        private final List<Request> requests = new CopyOnWriteArrayList<>();
        private final List<StreamingRequest> streamed = new ArrayList<>();
        private final List<Response> script = new CopyOnWriteArrayList<>();
        private CompletableFuture<Response> pending;

        private void script(Response... responses) {
            script.addAll(List.of(responses));
        }

        @Override
        public Response execute(Request request) {
            requests.add(request);
            return script.isEmpty() ? ok(JsonCodecTester.SUPPORTED_VERSIONS) : script.removeFirst();
        }

        @Override
        public CompletableFuture<Response> executeAsync(Request request) {
            return pending != null ? pending : CompletableFuture.completedFuture(execute(request));
        }

        @Override
        public boolean supportsStreaming() {
            return true;
        }

        @Override
        public StreamingResponse executeStreaming(StreamingRequest request) {
            streamed.add(request);
            return new StreamingResponse(429, Map.of(), InputStream.nullInputStream());
        }

        @Override
        public CompletableFuture<StreamingResponse> executeStreamingAsync(StreamingRequest request) {
            return CompletableFuture.completedFuture(executeStreaming(request));
        }
    }
}
