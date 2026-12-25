package io.github.fherbreteau.matrix_client.tck.transport;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import io.github.fherbreteau.matrix_client.core.transport.Method;
import io.github.fherbreteau.matrix_client.core.transport.Request;
import io.github.fherbreteau.matrix_client.core.transport.Response;
import io.github.fherbreteau.matrix_client.core.transport.StreamingRequest;
import io.github.fherbreteau.matrix_client.core.transport.StreamingResponse;
import io.github.fherbreteau.matrix_client.core.transport.Transport;

/** Redirect behaviour every transport must share. */
@Timeout(30)
abstract class RedirectTransportContractTest {

    private static final String MEDIA = "/_matrix/client/v1/media/download/example.org/id";
    private static final Map<String, String> CREDENTIALS = Map.of("Authorization", "Bearer secret", "Cookie",
            "session=secret", "X-Trace", "trace");

    private final List<String> received = new CopyOnWriteArrayList<>();
    private ExecutorService executor;
    private HttpServer origin;
    private HttpServer other;

    abstract Transport createTransport();

    @BeforeEach
    void startServers() throws IOException {
        executor = Executors.newCachedThreadPool();
        origin = start();
        other = start();
        for (HttpServer server : List.of(origin, other)) {
            server.createContext("/target", exchange -> {
                var headers = exchange.getRequestHeaders();
                received.add(headers.getFirst("Authorization") + " " + headers.getFirst("Cookie") + " "
                        + headers.getFirst("X-Trace") + " "
                        + headers.getFirst("Host").endsWith(":" + server.getAddress().getPort()));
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
            reply(exchange, status, "moved");
        });
    }

    private Request get(String path) {
        return new Request(Method.GET, url(origin, path), CREDENTIALS, null);
    }

    private StreamingRequest stream(String path) {
        return new StreamingRequest(Method.GET, url(origin, path), CREDENTIALS, null, -1);
    }

    private void followEveryWay() throws Exception {
        try (Transport transport = createTransport()) {
            assertThat(transport.execute(get(MEDIA)).body()).isEqualTo("done");
            assertThat(transport.executeAsync(get(MEDIA)).get(10, TimeUnit.SECONDS).body()).isEqualTo("done");
            try (StreamingResponse response = transport.executeStreaming(stream(MEDIA))) {
                assertThat(response.body().readAllBytes()).asString(StandardCharsets.UTF_8).isEqualTo("done");
            }
            try (StreamingResponse response = transport.executeStreamingAsync(stream(MEDIA)).get(10,
                    TimeUnit.SECONDS)) {
                assertThat(response.body().readAllBytes()).asString(StandardCharsets.UTF_8).isEqualTo("done");
            }
        }
    }

    @Test
    void followsSameOriginRedirectsWithCredentials() throws Exception {
        redirect(MEDIA, 307, "/target");

        followEveryWay();

        assertThat(received).hasSize(4).containsOnly("Bearer secret session=secret trace true");
    }

    @Test
    void dropsCredentialsOnCrossOriginRedirects() throws Exception {
        redirect(MEDIA, 308, url(other, "/target").toString());

        followEveryWay();

        assertThat(received).hasSize(4).containsOnly("null null trace true");
    }

    @Test
    void returnsRedirectsItMustNotFollow() throws Exception {
        redirect("/_matrix/client/v3/login/sso/redirect", 302, "/target");
        redirect(MEDIA + "/ftp", 302, "ftp://example.org/file");
        redirect(MEDIA + "/loop", 302, MEDIA + "/loop");
        try (Transport transport = createTransport()) {
            for (String path : List.of("/_matrix/client/v3/login/sso/redirect", MEDIA + "/ftp", MEDIA + "/loop")) {
                assertThat(transport.execute(get(path)).statusCode()).isEqualTo(302);
                assertThat(transport.executeAsync(get(path)).get(10, TimeUnit.SECONDS).statusCode()).isEqualTo(302);
            }
            Response post = transport.execute(new Request(Method.POST, url(origin, MEDIA + "/loop"), Map.of(), "{}"));
            assertThat(post.statusCode()).isEqualTo(302);
        }
        assertThat(received).isEmpty();
    }

    @Test
    void cancellationReachesTheTargetOfARedirect() throws Exception {
        CountDownLatch reached = new CountDownLatch(2);
        CountDownLatch cancelled = new CountDownLatch(1);
        CountDownLatch disconnected = new CountDownLatch(2);
        redirect(MEDIA, 307, "/held");
        origin.createContext("/held", exchange -> {
            reached.countDown();
            try {
                if (cancelled.await(10, TimeUnit.SECONDS)) {
                    exchange.sendResponseHeaders(200, 0);
                    OutputStream output = exchange.getResponseBody();
                    while (true) {
                        output.write(new byte[8192]);
                        output.flush();
                    }
                }
            } catch (IOException e) {
                disconnected.countDown();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        });
        try (Transport transport = createTransport()) {
            CompletableFuture<Response> buffered = transport.executeAsync(get(MEDIA));
            CompletableFuture<StreamingResponse> streamed = transport.executeStreamingAsync(stream(MEDIA));
            assertThat(reached.await(10, TimeUnit.SECONDS)).isTrue();

            assertThat(buffered.cancel(true)).isTrue();
            assertThat(streamed.cancel(true)).isTrue();
            cancelled.countDown();

            assertThat(disconnected.await(10, TimeUnit.SECONDS)).isTrue();
        }
    }
}
