package io.github.fherbreteau.matrix_client.http.apache5;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

import java.net.URI;
import java.util.Map;
import java.util.ServiceLoader;

import org.apache.hc.client5.http.impl.classic.CloseableHttpClient;
import org.apache.hc.client5.http.impl.classic.HttpClients;
import org.junit.jupiter.api.Test;

import io.github.fherbreteau.matrix_client.core.exception.TransportMatrixException;
import io.github.fherbreteau.matrix_client.core.transport.Method;
import io.github.fherbreteau.matrix_client.core.transport.Request;
import io.github.fherbreteau.matrix_client.core.transport.Transport;
import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;
import okhttp3.mockwebserver.RecordedRequest;
import okio.Buffer;

class Apache5HttpTransportTest {

    @Test
    void sendsTextRequestAndMapsResponseHeadersAndBody() throws Exception {
        try (MockWebServer server = new MockWebServer(); Apache5HttpTransport transport = new Apache5HttpTransport()) {
            server.enqueue(new MockResponse().setResponseCode(201).addHeader("X-Repeated", "first")
                    .addHeader("X-Repeated", "second").setBody("{\"ok\":true}"));

            var response = transport.execute(new Request(Method.POST, server.url("/echo").uri(),
                    Map.of("traceparent", "trace"), "{\"message\":\"hello\"}"));
            RecordedRequest recorded = server.takeRequest();

            assertThat(recorded.getMethod()).isEqualTo("POST");
            assertThat(recorded.getHeader("traceparent")).isEqualTo("trace");
            assertThat(recorded.getBody().readUtf8()).isEqualTo("{\"message\":\"hello\"}");
            assertThat(response.statusCode()).isEqualTo(201);
            assertThat(response.body()).isEqualTo("{\"ok\":true}");
            assertThat(response.getHeader("x-repeated")).isEqualTo("first, second");
        }
    }

    @Test
    void sendsBinaryBodiesAndSupportsEachHttpMethod() throws Exception {
        try (MockWebServer server = new MockWebServer(); Apache5HttpTransport transport = new Apache5HttpTransport()) {
            byte[] bytes = { 0, 1, 2, (byte) 255 };
            for (Method method : Method.values()) {
                server.enqueue(new MockResponse().setBody("ok"));
                var body = method == Method.POST || method == Method.PUT || method == Method.PATCH
                        ? new Request(method, server.url("/method").uri(), Map.of(), null, bytes)
                        : new Request(method, server.url("/method").uri(), Map.of(), null);
                transport.execute(body);
                RecordedRequest recorded = server.takeRequest();
                assertThat(recorded.getMethod()).isEqualTo(method.name());
                if (body.binaryBody() != null) {
                    assertThat(recorded.getBody().readByteArray()).containsExactly(bytes);
                }
            }
        }
    }

    @Test
    void returnsBinaryResponsesAndSupportsAsyncExecution() throws Exception {
        try (MockWebServer server = new MockWebServer();
                Apache5HttpTransport transport = new Apache5HttpTransport();
                Buffer buffer = new Buffer()) {
            server.enqueue(new MockResponse().addHeader("Content-Type", "application/octet-stream")
                    .setBody(buffer.write(new byte[] { 0, (byte) 255 })));
            server.enqueue(new MockResponse().setBody("async"));

            var binary = transport.execute(new Request(Method.GET, server.url("/binary").uri(), Map.of(), null));
            var async = transport.executeAsync(new Request(Method.GET, server.url("/async").uri(), Map.of(), null))
                    .get();

            assertThat(binary.body()).isNull();
            assertThat(binary.binaryBody()).containsExactly(0, (byte) 255);
            assertThat(async.body()).isEqualTo("async");
        }
    }

    @Test
    void convertsConnectionFailuresAndRegistersWithServiceLoader() {
        try (Apache5HttpTransport transport = new Apache5HttpTransport()) {
            Request request = new Request(Method.GET, URI.create("http://127.0.0.1:1/unreachable"), Map.of(), null);
            assertThatExceptionOfType(TransportMatrixException.class).isThrownBy(() -> transport.execute(request));
        }
        assertThat(ServiceLoader.load(Transport.class).stream().map(ServiceLoader.Provider::get)
                .anyMatch(Apache5HttpTransport.class::isInstance)).isTrue();
    }

    @Test
    void validatesUrlsAndInjectedClient() throws Exception {
        try (Apache5HttpTransport transport = new Apache5HttpTransport()) {
            Request request = new Request(Method.GET, URI.create("/relative"), Map.of(), null);
            assertThatExceptionOfType(IllegalArgumentException.class).isThrownBy(() -> transport.execute(request));
        }
        assertThatExceptionOfType(NullPointerException.class).isThrownBy(() -> new Apache5HttpTransport(null));
        try (CloseableHttpClient client = HttpClients.createDefault()) {
            assertThat(new Apache5HttpTransport(client)).isNotNull();
        }
    }
}
