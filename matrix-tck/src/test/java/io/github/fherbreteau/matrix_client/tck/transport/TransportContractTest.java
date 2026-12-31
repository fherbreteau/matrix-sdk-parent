package io.github.fherbreteau.matrix_client.tck.transport;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.sun.net.httpserver.HttpServer;

import io.github.fherbreteau.matrix_client.core.transport.Method;
import io.github.fherbreteau.matrix_client.core.transport.Request;
import io.github.fherbreteau.matrix_client.core.transport.Response;
import io.github.fherbreteau.matrix_client.core.transport.Transport;

/** Body presence and charset behaviour every transport must share. */
abstract class TransportContractTest {

    private HttpServer server;

    abstract Transport createTransport();

    @BeforeEach
    void startServer() throws IOException {
        server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        server.start();
    }

    @AfterEach
    void stopServer() {
        server.stop(0);
    }

    private Response get(int status, String contentType, byte[] body) {
        server.createContext("/" + status, exchange -> {
            if (contentType != null) {
                exchange.getResponseHeaders().add("Content-Type", contentType);
            }
            boolean bodiless = status == 204 || status == 304;
            // 0 means chunked for HttpServer, -1 means an empty body
            exchange.sendResponseHeaders(status, bodiless || body.length == 0 ? -1 : body.length);
            try (OutputStream output = exchange.getResponseBody()) {
                if (!bodiless) {
                    output.write(body);
                }
            }
        });
        URI url = URI.create(
                "http://" + server.getAddress().getHostString() + ":" + server.getAddress().getPort() + "/" + status);
        try (Transport transport = createTransport()) {
            return transport.execute(new Request(Method.GET, url, Map.of(), null));
        }
    }

    @Test
    void reportsAnAbsentBody() {
        Response response = get(204, null, new byte[0]);

        assertThat(response.binaryBody()).isNull();
        assertThat(response.body()).isNull();
    }

    @Test
    void reportsAnEmptyBody() {
        Response response = get(200, "application/octet-stream", new byte[0]);

        assertThat(response.binaryBody()).isEmpty();
        assertThat(response.body()).isNull();
    }

    @Test
    void decodesJsonAsUtf8() {
        Response response = get(200, "application/json", "{\"a\":\"é\"}".getBytes(StandardCharsets.UTF_8));

        assertThat(response.body()).isEqualTo("{\"a\":\"é\"}");
    }

    @Test
    void decodesTextWithItsDeclaredCharset() {
        byte[] bytes = "é".getBytes(StandardCharsets.ISO_8859_1);

        Response response = get(200, "text/plain; charset=ISO-8859-1", bytes);

        assertThat(response.body()).isEqualTo("é");
        assertThat(response.binaryBody()).containsExactly(bytes);
    }

    @Test
    void decodesTextWithoutAUsableCharsetAsUtf8() {
        byte[] bytes = "é".getBytes(StandardCharsets.UTF_8);

        assertThat(get(200, "text/plain", bytes).body()).isEqualTo("é");
        assertThat(get(201, "text/plain; charset=unknown-charset", bytes).body()).isEqualTo("é");
    }

    @Test
    void sendsATextualBodyWithTheContentTypeOfItsHeaders() {
        AtomicReference<String> received = new AtomicReference<>();
        server.createContext("/form", exchange -> {
            String type = String.join(",", exchange.getRequestHeaders().get("Content-Type"));
            byte[] body = exchange.getRequestBody().readAllBytes();
            received.set(type + " " + new String(body, StandardCharsets.UTF_8));
            exchange.sendResponseHeaders(200, -1);
            exchange.close();
        });
        URI url = URI.create(
                "http://" + server.getAddress().getHostString() + ":" + server.getAddress().getPort() + "/form");
        try (Transport transport = createTransport()) {
            Map<String, String> headers = Map.of("Content-Type", "application/x-www-form-urlencoded");
            transport.execute(new Request(Method.POST, url, headers, "a=%20b"));
            assertThat(received.get()).isEqualTo("application/x-www-form-urlencoded a=%20b");
            received.set(null);
            transport.executeAsync(new Request(Method.POST, url, headers, "a=%20b")).join();
            assertThat(received.get()).isEqualTo("application/x-www-form-urlencoded a=%20b");
        }
    }
}
