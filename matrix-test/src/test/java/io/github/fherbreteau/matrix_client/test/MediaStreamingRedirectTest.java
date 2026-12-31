package io.github.fherbreteau.matrix_client.test;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Supplier;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import io.github.fherbreteau.matrix_client.core.MatrixClient;
import io.github.fherbreteau.matrix_client.core.MatrixClientFactory;
import io.github.fherbreteau.matrix_client.core.MediaDownload;
import io.github.fherbreteau.matrix_client.core.transport.Transport;
import io.github.fherbreteau.matrix_client.http.apache5.Apache5HttpTransport;
import io.github.fherbreteau.matrix_client.http.jdk.JdkHttpTransport;
import io.github.fherbreteau.matrix_client.http.okhttp.OkHttpTransport;
import io.github.fherbreteau.matrix_client.jackson2.Jackson2JsonCodec;

/**
 * A streamed download and thumbnail redirected by the homeserver, through the whole client and each HTTP transport.
 */
class MediaStreamingRedirectTest {

    private static final List<Supplier<Transport>> TRANSPORTS = List.of(JdkHttpTransport::new, OkHttpTransport::new,
            Apache5HttpTransport::new);

    private final List<String> homeserverCredentials = Collections.synchronizedList(new ArrayList<>());
    private final List<String> storageCredentials = Collections.synchronizedList(new ArrayList<>());
    private HttpServer homeserver;
    private HttpServer storage;

    @BeforeEach
    void startServers() throws IOException {
        storage = server();
        storage.createContext("/", exchange -> {
            storageCredentials.add(String.valueOf(exchange.getRequestHeaders().getFirst("Authorization")));
            reply(exchange, 200, "media");
        });
        homeserver = server();
        homeserver.createContext("/_matrix/client/versions",
                exchange -> reply(exchange, 200, "{\"versions\":[\"v1.11\"]}"));
        homeserver.createContext("/_matrix/client/v1/media/", exchange -> {
            homeserverCredentials.add(exchange.getRequestHeaders().getFirst("Authorization"));
            exchange.getResponseHeaders().set("Location",
                    "http://127.0.0.1:" + storage.getAddress().getPort() + "/content");
            reply(exchange, 307, "");
        });
    }

    @AfterEach
    void stopServers() {
        homeserver.stop(0);
        storage.stop(0);
    }

    @Test
    void followsTheRedirectWithoutTheAccessToken() throws Exception {
        for (Supplier<Transport> transport : TRANSPORTS) {
            try (MatrixClient client = MatrixClientFactory
                    .factory("http://127.0.0.1:" + homeserver.getAddress().getPort()).jsonCodec(new Jackson2JsonCodec())
                    .transport(transport.get()).withAccessToken("@alice:example.org", "token").build()) {
                assertMedia(client.mediaManagement().downloadStream("example.org", "id", null, null));
                assertMedia(
                        client.mediaManagement().thumbnailStream("example.org", "id", 8, 8, "crop", null, null, null));
            }
        }

        assertThat(homeserverCredentials).hasSize(6).containsOnly("Bearer token");
        assertThat(storageCredentials).hasSize(6).containsOnly("null");
    }

    private static void assertMedia(MediaDownload download) throws IOException {
        try (download) {
            assertThat(new String(download.content().readAllBytes(), StandardCharsets.UTF_8)).isEqualTo("media");
        }
    }

    private static HttpServer server() throws IOException {
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.start();
        return server;
    }

    private static void reply(HttpExchange exchange, int status, String body) throws IOException {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json");
        exchange.sendResponseHeaders(status, bytes.length == 0 ? -1 : bytes.length);
        try (OutputStream response = exchange.getResponseBody()) {
            response.write(bytes);
        }
    }
}
