package io.github.fherbreteau.matrix_client.test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.BiConsumer;
import java.util.function.Supplier;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.TestFactory;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import io.github.fherbreteau.matrix_client.core.MatrixClientFactory;
import io.github.fherbreteau.matrix_client.core.RoomManagement;
import io.github.fherbreteau.matrix_client.core.appservice.ApplicationService;
import io.github.fherbreteau.matrix_client.core.codec.JsonCodec;
import io.github.fherbreteau.matrix_client.core.transport.Transport;
import io.github.fherbreteau.matrix_client.gson.GsonJsonCodec;
import io.github.fherbreteau.matrix_client.http.apache5.Apache5HttpTransport;
import io.github.fherbreteau.matrix_client.http.jdk.JdkHttpTransport;
import io.github.fherbreteau.matrix_client.http.okhttp.OkHttpTransport;
import io.github.fherbreteau.matrix_client.jackson2.Jackson2JsonCodec;
import io.github.fherbreteau.matrix_client.jackson3.Jackson3JsonCodec;
import io.github.fherbreteau.matrix_client.jsonb.JsonbJsonCodec;
import io.github.fherbreteau.matrix_client.model.RoomId;
import io.github.fherbreteau.matrix_client.model.UserId;
import io.github.fherbreteau.matrix_client.model.events.UnknownEventContent;
import io.github.fherbreteau.matrix_client.model.room.Visibility;

/**
 * Application service requests sent over real HTTP by every transport and codec, to a server which answers with the
 * identity of the request it received.
 */
class ApplicationServiceHttpTest {

    private record Received(String method, String target, String authorization, String body) {
    }

    private final List<Received> received = new CopyOnWriteArrayList<>();
    private ExecutorService serverExecutor;
    private HttpServer server;

    @BeforeEach
    void startServer() throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        serverExecutor = Executors.newVirtualThreadPerTaskExecutor();
        server.setExecutor(serverExecutor);
        server.createContext("/", this::answer);
        server.start();
    }

    @AfterEach
    void stopServer() {
        server.stop(0);
        serverExecutor.close();
    }

    private void answer(HttpExchange exchange) throws IOException {
        URI uri = exchange.getRequestURI();
        received.add(new Received(exchange.getRequestMethod(), uri.toString(),
                exchange.getRequestHeaders().getFirst("Authorization"),
                new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8)));
        String path = uri.getPath();
        String body;
        if (path.endsWith("/versions")) {
            body = "{\"versions\":[\"v1.17\"]}";
        } else if (path.endsWith("/register")) {
            body = "{\"user_id\":\"@_irc_alice:example.org\"}";
        } else if (path.endsWith("/ping")) {
            body = "{\"duration_ms\":42}";
        } else if (path.contains("/send/")) {
            String query = URLDecoder.decode(uri.getRawQuery(), StandardCharsets.UTF_8);
            body = "{\"event_id\":\"$" + query.substring(query.indexOf('@') + 1, query.indexOf(':')) + "\"}";
        } else {
            body = "{}";
        }
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().add("Content-Type", "application/json");
        exchange.sendResponseHeaders(200, bytes.length);
        exchange.getResponseBody().write(bytes);
        exchange.close();
    }

    /** Runs the scenario once for every transport and codec. */
    private Stream<DynamicTest> onEveryProvider(BiConsumer<Transport, JsonCodec> scenario) {
        List<Supplier<Transport>> transports = List.of(JdkHttpTransport::new, OkHttpTransport::new,
                Apache5HttpTransport::new);
        List<Supplier<JsonCodec>> codecs = List.of(Jackson2JsonCodec::new, Jackson3JsonCodec::new, GsonJsonCodec::new,
                JsonbJsonCodec::new);
        return transports.stream().flatMap(transportFactory -> codecs.stream().map(codecFactory -> {
            JsonCodec codec = codecFactory.get();
            Transport transport = transportFactory.get();
            String name = transport.getClass().getSimpleName() + " with " + codec.getClass().getSimpleName();
            return DynamicTest.dynamicTest(name, () -> {
                try (transport) {
                    received.clear();
                    scenario.accept(transport, codec);
                }
            });
        }));
    }

    private ApplicationService applicationService(Transport transport, JsonCodec codec) {
        return MatrixClientFactory.factory("http://127.0.0.1:" + server.getAddress().getPort()).transport(transport)
                .jsonCodec(codec).applicationService("secret");
    }

    @TestFactory
    Stream<DynamicTest> sendsItsOwnOperationsWithTheTokenOnly() {
        return onEveryProvider(this::assertOwnOperations);
    }

    private void assertOwnOperations(Transport transport, JsonCodec codec) {
        try (ApplicationService appService = applicationService(transport, codec)) {
            received.clear();

            assertThat(appService.registerUser("_irc_alice")).isEqualTo(UserId.of("@_irc_alice:example.org"));
            assertThat(appService.ping("irc", "t1")).isEqualTo(Duration.ofMillis(42));
            appService.publishRoom("irc", RoomId.of("!room:example.org"), Visibility.PUBLIC);

            assertThat(received).extracting(Received::method, Received::target).containsExactly(
                    tuple("POST", "/_matrix/client/v3/register"),
                    tuple("POST", "/_matrix/client/v1/appservice/irc/ping"),
                    tuple("PUT", "/_matrix/client/v3/directory/list/appservice/irc/%21room%3Aexample.org"));
            assertThat(received).extracting(Received::authorization).containsOnly("Bearer secret");
            assertThat(received.get(0).body()).contains("\"type\":\"m.login.application_service\"",
                    "\"inhibit_login\":true", "\"username\":\"_irc_alice\"").doesNotContain("null");
            assertThat(received.get(1).body()).isEqualTo("{\"transaction_id\":\"t1\"}");
            assertThat(received.get(2).body()).isEqualTo("{\"visibility\":\"public\"}");
        }
    }

    @TestFactory
    Stream<DynamicTest> keepsConcurrentVirtualUsersApart() {
        return onEveryProvider(this::assertUsersApart);
    }

    private void assertUsersApart(Transport transport, JsonCodec codec) {
        try (ApplicationService appService = applicationService(transport, codec);
                ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor()) {
            List<CompletableFuture<Void>> calls = IntStream.range(0, 50).mapToObj(index -> {
                RoomManagement room = appService.client(UserId.of("@u" + index + ":example.org"))
                        .getRoomById(RoomId.of("!room:example.org"));
                return CompletableFuture.runAsync(() -> assertThat(
                        room.sendEvent("t" + index, new UnknownEventContent("org.example.ping", Map.of())).value())
                        .isEqualTo("$u" + index), executor);
            }).toList();

            calls.forEach(CompletableFuture::join);
        }
    }
}
