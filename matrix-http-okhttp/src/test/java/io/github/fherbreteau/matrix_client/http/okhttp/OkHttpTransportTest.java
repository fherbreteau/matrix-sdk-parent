package io.github.fherbreteau.matrix_client.http.okhttp;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

import java.io.IOException;
import java.net.URI;
import java.util.Map;
import java.util.ServiceLoader;

import org.junit.jupiter.api.Test;

import io.github.fherbreteau.matrix_client.core.exception.TransportMatrixException;
import io.github.fherbreteau.matrix_client.core.transport.Method;
import io.github.fherbreteau.matrix_client.core.transport.Request;
import io.github.fherbreteau.matrix_client.core.transport.Transport;
import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;
import okhttp3.mockwebserver.RecordedRequest;

class OkHttpTransportTest {

    @Test
    void mapsRequestsAndResponsesAndRegistersWithServiceLoader() throws Exception {
        try (MockWebServer server = new MockWebServer()) {
            server.enqueue(new MockResponse().setResponseCode(200).addHeader("X-Repeated", "first")
                    .addHeader("X-Repeated", "second").setBody("{\"ok\":true}"));
            OkHttpTransport transport = new OkHttpTransport();

            var response = transport.execute(new Request(Method.POST, server.url("/echo").uri(),
                    Map.of("traceparent", "trace"), "{\"message\":\"hello\"}"));
            RecordedRequest recorded = server.takeRequest();

            assertThat(recorded.getMethod()).isEqualTo("POST");
            assertThat(recorded.getHeader("traceparent")).isEqualTo("trace");
            assertThat(recorded.getBody().readUtf8()).isEqualTo("{\"message\":\"hello\"}");
            assertThat(response.statusCode()).isEqualTo(200);
            assertThat(response.body()).isEqualTo("{\"ok\":true}");
            assertThat(response.getHeader("x-repeated")).isEqualTo("first, second");
            assertThat(ServiceLoader.load(Transport.class).stream().map(ServiceLoader.Provider::get)
                    .anyMatch(OkHttpTransport.class::isInstance)).isTrue();
        }
    }

    @Test
    void sendsBinaryRequestsAndReturnsBinaryResponses() throws Exception {
        try (MockWebServer server = new MockWebServer()) {
            byte[] bytes = { 0, 1, 2, (byte) 255 };
            server.enqueue(new MockResponse().setBody(new okio.Buffer().write(bytes)));
            OkHttpTransport transport = new OkHttpTransport();

            var response = transport
                    .execute(new Request(Method.PUT, server.url("/media").uri(), Map.of(), null, bytes));

            assertThat(server.takeRequest().getBody().readByteArray()).containsExactly(bytes);
            assertThat(response.body()).isNull();
            assertThat(response.binaryBody()).containsExactly(bytes);
        }
    }

    @Test
    void executesAsynchronouslyAndConvertsConnectionFailures() throws Exception {
        try (MockWebServer server = new MockWebServer()) {
            server.enqueue(new MockResponse().setBody("ok"));
            OkHttpTransport transport = new OkHttpTransport();
            assertThat(
                    transport.executeAsync(new Request(Method.GET, server.url("/").uri(), Map.of(), null)).get().body())
                    .isEqualTo("ok");
        }

        assertThatExceptionOfType(TransportMatrixException.class).isThrownBy(() -> new OkHttpTransport()
                .execute(new Request(Method.GET, URI.create("http://127.0.0.1:1/unreachable"), Map.of(), null)));
    }

    @Test
    void rejectsRelativeUrlsAndNullClient() {
        assertThatExceptionOfType(IllegalArgumentException.class).isThrownBy(
                () -> new OkHttpTransport().execute(new Request(Method.GET, URI.create("/relative"), Map.of(), null)));
        assertThatExceptionOfType(NullPointerException.class).isThrownBy(() -> new OkHttpTransport(null));
    }
}
