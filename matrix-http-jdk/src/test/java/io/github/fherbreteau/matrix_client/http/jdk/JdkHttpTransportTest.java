package io.github.fherbreteau.matrix_client.http.jdk;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

import java.net.URI;
import java.net.http.HttpClient;
import java.time.Duration;
import java.util.Map;
import java.util.ServiceLoader;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;

import org.junit.jupiter.api.Test;

import io.github.fherbreteau.matrix_client.core.exception.TransportMatrixException;
import io.github.fherbreteau.matrix_client.core.transport.Method;
import io.github.fherbreteau.matrix_client.core.transport.Request;
import io.github.fherbreteau.matrix_client.core.transport.Response;
import io.github.fherbreteau.matrix_client.core.transport.Transport;
import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;
import okhttp3.mockwebserver.RecordedRequest;
import okio.Buffer;

class JdkHttpTransportTest {

    @Test
    void mapsGetPostPutPatchAndDeleteRequests() throws Exception {
        try (MockWebServer server = new MockWebServer(); JdkHttpTransport transport = new JdkHttpTransport()) {
            for (Method method : Method.values()) {
                server.enqueue(new MockResponse().addHeader("X-Repeated", "first").addHeader("X-Repeated", "second")
                        .setBody("response"));
                Request request = new Request(method, server.url("/echo").uri(), Map.of("traceparent", "trace"),
                        method == Method.POST || method == Method.PUT ? "{\"x\":\"é\"}" : null);

                Response response = transport.execute(request);
                RecordedRequest recorded = server.takeRequest();

                assertThat(recorded.getMethod()).isEqualTo(method.name());
                assertThat(recorded.getHeader("traceparent")).isEqualTo("trace");
                assertThat(response.statusCode()).isEqualTo(200);
                assertThat(response.body()).isEqualTo("response");
                assertThat(response.getHeader("X-Repeated")).isEqualTo("first, second");
            }
        }
    }

    @Test
    void sendsBinaryBodiesAndMapsBinaryAndErrorResponses() throws Exception {
        try (MockWebServer server = new MockWebServer();
                JdkHttpTransport transport = new JdkHttpTransport();
                Buffer buffer = new Buffer()) {
            byte[] bytes = { 0, 1, 2, (byte) 255 };

            for (Method method : new Method[] { Method.POST, Method.PUT }) {
                server.enqueue(new MockResponse().setBody("ok"));
                transport.execute(new Request(method, server.url("/binary-request").uri(), Map.of(), null, bytes));
                assertThat(server.takeRequest().getBody().readByteArray()).containsExactly(bytes);
            }

            server.enqueue(new MockResponse().addHeader("Content-Type", "application/octet-stream")
                    .setBody(buffer.write(bytes)));
            Response binary = transport.execute(new Request(Method.GET, server.url("/binary").uri(), Map.of(), null));
            server.enqueue(new MockResponse().setResponseCode(404)
                    .setBody("{\"errcode\":\"M_NOT_FOUND\",\"error\":\"missing\"}"));
            Response error = transport.execute(new Request(Method.GET, server.url("/not-found").uri(), Map.of(), null));

            assertThat(binary.statusCode()).isEqualTo(200);
            assertThat(binary.body()).isNull();
            assertThat(binary.binaryBody()).containsExactly(bytes);
            assertThat(error.statusCode()).isEqualTo(404);
            assertThat(error.body()).contains("M_NOT_FOUND");
        }
    }

    @Test
    void executesAsynchronouslyAndPreservesPropagationHeaders() throws Exception {
        try (MockWebServer server = new MockWebServer(); JdkHttpTransport transport = new JdkHttpTransport()) {
            server.enqueue(new MockResponse().setBody("async"));
            CompletableFuture<Response> future = transport.executeAsync(new Request(Method.POST,
                    server.url("/echo").uri(), Map.of("traceparent", "00-abc", "baggage", "tenant=example"), "{}"));

            assertThat(future.get().body()).isEqualTo("async");
            RecordedRequest recorded = server.takeRequest();
            assertThat(recorded.getHeader("traceparent")).isEqualTo("00-abc");
            assertThat(recorded.getHeader("baggage")).isEqualTo("tenant=example");
            Transport discovered = ServiceLoader.load(Transport.class).stream().map(ServiceLoader.Provider::get)
                    .filter(JdkHttpTransport.class::isInstance).findFirst().orElse(null);
            assertThat(discovered).isInstanceOf(JdkHttpTransport.class);
        }
    }

    @Test
    void convertsConnectionFailures() throws Exception {
        try (HttpClient client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(2)).build();
                JdkHttpTransport transport = new JdkHttpTransport(client)) {

            Request failed = new Request(Method.GET, URI.create("http://127.0.0.1:1/failure"), Map.of(), null);
            assertThatExceptionOfType(TransportMatrixException.class).isThrownBy(() -> transport.execute(failed));
        }
    }

    @Test
    void convertsAsyncConnectionFailuresAndRejectsInvalidUrls() throws Exception {
        try (HttpClient client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(2)).build();
                JdkHttpTransport transport = new JdkHttpTransport(client)) {
            CompletableFuture<Response> failed = transport
                    .executeAsync(new Request(Method.GET, URI.create("http://127.0.0.1:1/failure"), Map.of(), null));
            assertThatExceptionOfType(ExecutionException.class).isThrownBy(failed::get)
                    .withCauseInstanceOf(TransportMatrixException.class);
        }
        try (JdkHttpTransport transport = new JdkHttpTransport()) {
            assertThatExceptionOfType(IllegalArgumentException.class).isThrownBy(
                    () -> transport.execute(new Request(Method.GET, URI.create("/relative"), Map.of(), null)));
        }
        assertThatExceptionOfType(NullPointerException.class).isThrownBy(() -> new JdkHttpTransport(null));
    }

    @Test
    void closesInjectedHttpClient() throws Exception {
        HttpClient client = HttpClient.newHttpClient();
        JdkHttpTransport transport = new JdkHttpTransport(client);

        transport.close();

        assertThat(client.isTerminated()).isTrue();
    }

    @Test
    void handlesUtf8AndInvalidBinaryResponsesWithoutContentType() throws Exception {
        try (MockWebServer server = new MockWebServer();
                JdkHttpTransport transport = new JdkHttpTransport();
                Buffer buffer = new Buffer()) {
            server.enqueue(new MockResponse().setBody("plain text"));
            Response text = transport.execute(new Request(Method.GET, server.url("/text").uri(), Map.of(), null));
            server.enqueue(new MockResponse().setBody(buffer.write(new byte[] { (byte) 255 })));
            Response binary = transport.execute(new Request(Method.GET, server.url("/binary").uri(), Map.of(), null));

            assertThat(text.body()).isEqualTo("plain text");
            assertThat(binary.body()).isNull();
            assertThat(binary.binaryBody()).containsExactly((byte) 255);
        }
    }

}
