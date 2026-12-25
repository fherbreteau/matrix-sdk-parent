package io.github.fherbreteau.matrix_client.http.jdk;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import io.github.fherbreteau.matrix_client.core.exception.TransportMatrixException;
import io.github.fherbreteau.matrix_client.core.transport.Method;
import io.github.fherbreteau.matrix_client.core.transport.Request;
import io.github.fherbreteau.matrix_client.core.transport.Response;
import io.github.fherbreteau.matrix_client.core.transport.StreamingRequest;
import io.github.fherbreteau.matrix_client.core.transport.StreamingResponse;

@Timeout(30)
class JdkHttpTransportStreamingTest {

    private static final String MEDIA = "/_matrix/client/v1/media/download/example.org/id";

    private final List<String> authorizations = new ArrayList<>();
    private ExecutorService executor;
    private HttpServer origin;
    private HttpServer other;

    @BeforeEach
    void startServers() throws IOException {
        executor = Executors.newCachedThreadPool();
        origin = start();
        other = start();
        for (HttpServer server : List.of(origin, other)) {
            server.createContext("/target", exchange -> {
                authorizations.add(exchange.getRequestHeaders().getFirst("Authorization"));
                reply(exchange, 200, "done");
            });
        }
    }

    @AfterEach
    void stopServers() {
        origin.stop(0);
        other.stop(0);
        executor.shutdownNow();
    }

    private HttpServer start() throws IOException {
        HttpServer server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        server.setExecutor(executor);
        server.start();
        return server;
    }

    private static URI url(HttpServer server, String path) {
        return URI.create("http://" + server.getAddress().getHostString() + ":" + server.getAddress().getPort() + path);
    }

    private static void reply(HttpExchange exchange, int status, String body) throws IOException {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        exchange.sendResponseHeaders(status, bytes.length);
        try (OutputStream output = exchange.getResponseBody()) {
            output.write(bytes);
        }
    }

    private void redirect(String path, int status, String location) {
        origin.createContext(path, exchange -> {
            exchange.getResponseHeaders().add("Location", location);
            reply(exchange, status, "");
        });
    }

    private static Request authorized(URI url) {
        return new Request(Method.GET, url, Map.of("Authorization", "Bearer secret"), null);
    }

    @Test
    void followsSameOriginRedirectsWithCredentials() throws Exception {
        redirect(MEDIA, 307, "/target");
        try (JdkHttpTransport transport = new JdkHttpTransport()) {
            assertThat(transport.execute(authorized(url(origin, MEDIA))).body()).isEqualTo("done");
            assertThat(transport.executeAsync(authorized(url(origin, MEDIA))).get().body()).isEqualTo("done");
        }
        assertThat(authorizations).containsExactly("Bearer secret", "Bearer secret");
    }

    @Test
    void dropsCredentialsOnCrossOriginRedirects() throws Exception {
        redirect(MEDIA, 308, url(other, "/target").toString());
        try (JdkHttpTransport transport = new JdkHttpTransport()) {
            assertThat(transport.execute(authorized(url(origin, MEDIA))).body()).isEqualTo("done");
            assertThat(transport.executeAsync(authorized(url(origin, MEDIA))).get().body()).isEqualTo("done");
            try (StreamingResponse response = transport.executeStreaming(new StreamingRequest(Method.GET,
                    url(origin, MEDIA), Map.of("authorization", "Bearer secret"), null, -1))) {
                assertThat(response.body().readAllBytes()).asString(StandardCharsets.UTF_8).isEqualTo("done");
            }
        }
        assertThat(authorizations).containsExactly(null, null, null);
    }

    @Test
    void returnsRedirectsItMustNotFollow() {
        redirect("/_matrix/client/v3/sync", 302, "/target");
        redirect(MEDIA + "/ftp", 302, "ftp://example.org/file");
        redirect(MEDIA + "/invalid", 302, "http://[invalid");
        redirect(MEDIA + "/loop", 302, MEDIA + "/loop");
        redirect(MEDIA + "/other-status", 300, "/target");
        try (JdkHttpTransport transport = new JdkHttpTransport()) {
            for (String path : List.of("/_matrix/client/v3/sync", MEDIA + "/ftp", MEDIA + "/invalid",
                    MEDIA + "/loop")) {
                assertThat(transport.execute(authorized(url(origin, path))).statusCode()).isEqualTo(302);
            }
            assertThat(transport.execute(authorized(url(origin, MEDIA + "/other-status"))).statusCode()).isEqualTo(300);
            Response post = transport.execute(new Request(Method.POST, url(origin, MEDIA + "/loop"), Map.of(), "{}"));
            assertThat(post.statusCode()).isEqualTo(302);
        }
        assertThat(authorizations).isEmpty();
    }

    @Test
    void deliversALargeBodyBeforeItIsFullySent() throws Exception {
        int chunk = 1 << 20;
        int chunks = 64;
        CountDownLatch firstChunkRead = new CountDownLatch(1);
        origin.createContext("/large", exchange -> {
            exchange.sendResponseHeaders(200, (long) chunk * chunks);
            try (OutputStream output = exchange.getResponseBody()) {
                output.write(new byte[chunk]);
                output.flush();
                // A transport buffering the whole body never releases this latch
                if (firstChunkRead.await(10, TimeUnit.SECONDS)) {
                    for (int i = 1; i < chunks; i++) {
                        output.write(new byte[chunk]);
                    }
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        });
        try (JdkHttpTransport transport = new JdkHttpTransport();
                StreamingResponse response = transport
                        .executeStreaming(new StreamingRequest(Method.GET, url(origin, "/large"), null, null, -1))) {
            InputStream body = response.body();
            assertThat(body.readNBytes(chunk)).hasSize(chunk);
            firstChunkRead.countDown();
            assertThat(body.transferTo(OutputStream.nullOutputStream())).isEqualTo((long) chunk * (chunks - 1));
        }
    }

    @Test
    void uploadsAStreamOnceWithoutClosingIt() throws Exception {
        List<String> received = new ArrayList<>();
        origin.createContext("/upload", exchange -> {
            received.add(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8) + ' '
                    + exchange.getRequestHeaders().getFirst("Content-Length"));
            reply(exchange, 200, "ok");
        });
        try (JdkHttpTransport transport = new JdkHttpTransport()) {
            for (long length : new long[] { 5, -1, 0 }) {
                AtomicBoolean closed = new AtomicBoolean();
                InputStream body = new ByteArrayInputStream("hello".getBytes(StandardCharsets.UTF_8)) {
                    @Override
                    public void close() {
                        closed.set(true);
                    }
                };
                transport
                        .executeStreamingAsync(
                                new StreamingRequest(Method.POST, url(origin, "/upload"), Map.of(), body, length))
                        .get().close();
                assertThat(closed).isFalse();
            }
        }
        assertThat(received).containsExactly("hello 5", "hello null", " 0");
    }

    @Test
    void cancellationReachesTheServer() throws Exception {
        CountDownLatch received = new CountDownLatch(1);
        CountDownLatch disconnected = new CountDownLatch(1);
        origin.createContext("/slow", exchange -> {
            exchange.sendResponseHeaders(200, 0);
            OutputStream output = exchange.getResponseBody();
            try {
                output.write(1);
                output.flush();
                received.countDown();
                while (true) {
                    output.write(new byte[8192]);
                    output.flush();
                }
            } catch (IOException e) {
                disconnected.countDown();
            }
        });
        try (JdkHttpTransport transport = new JdkHttpTransport()) {
            CompletableFuture<Response> future = transport
                    .executeAsync(new Request(Method.GET, url(origin, "/slow"), Map.of(), null));
            assertThat(received.await(10, TimeUnit.SECONDS)).isTrue();

            assertThat(future.cancel(true)).isTrue();

            assertThat(disconnected.await(10, TimeUnit.SECONDS)).isTrue();
            assertThat(future).isCancelled();
        }
    }

    @Test
    void cancellationBeforeTheResponseReachesTheServer() throws Exception {
        HeldExchange held = hold("/held");
        try (JdkHttpTransport transport = new JdkHttpTransport()) {
            assertCancelled(transport.executeAsync(new Request(Method.GET, url(origin, "/held"), Map.of(), null)),
                    held);
        }
    }

    @Test
    void cancellationOfAStreamingRequestReachesTheServer() throws Exception {
        HeldExchange held = hold("/held");
        try (JdkHttpTransport transport = new JdkHttpTransport()) {
            assertCancelled(transport.executeStreamingAsync(
                    new StreamingRequest(Method.GET, url(origin, "/held"), null, null, -1)), held);
        }
    }

    @Test
    void cancellationReachesTheTargetOfARedirect() throws Exception {
        redirect(MEDIA, 307, "/held");
        HeldExchange held = hold("/held");
        try (JdkHttpTransport transport = new JdkHttpTransport()) {
            assertCancelled(transport.executeAsync(authorized(url(origin, MEDIA))), held);
        }
    }

    private record HeldExchange(CountDownLatch received, CountDownLatch cancelled, CountDownLatch disconnected) {
    }

    /** Sends nothing back until the client has cancelled, then writes until the connection fails. */
    private HeldExchange hold(String path) {
        HeldExchange held = new HeldExchange(new CountDownLatch(1), new CountDownLatch(1), new CountDownLatch(1));
        origin.createContext(path, exchange -> {
            held.received().countDown();
            try {
                if (held.cancelled().await(10, TimeUnit.SECONDS)) {
                    exchange.sendResponseHeaders(200, 0);
                    OutputStream output = exchange.getResponseBody();
                    while (true) {
                        output.write(new byte[8192]);
                        output.flush();
                    }
                }
            } catch (IOException e) {
                held.disconnected().countDown();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        });
        return held;
    }

    private static void assertCancelled(CompletableFuture<?> future, HeldExchange held) throws InterruptedException {
        assertThat(held.received().await(10, TimeUnit.SECONDS)).isTrue();

        assertThat(future.cancel(true)).isTrue();
        held.cancelled().countDown();

        assertThat(held.disconnected().await(10, TimeUnit.SECONDS)).isTrue();
        assertThat(future).isCancelled();
    }

    @Test
    void reportsStreamingFailures() {
        StreamingRequest request = new StreamingRequest(Method.GET, URI.create("http://127.0.0.1:1/"), null, null, -1);
        try (JdkHttpTransport transport = new JdkHttpTransport()) {
            assertThat(transport.supportsStreaming()).isTrue();
            assertThatExceptionOfType(TransportMatrixException.class)
                    .isThrownBy(() -> transport.executeStreaming(request));
            assertThat(transport.executeStreamingAsync(request)).failsWithin(10, TimeUnit.SECONDS).withThrowableThat()
                    .withCauseInstanceOf(TransportMatrixException.class);
        }
    }
}
