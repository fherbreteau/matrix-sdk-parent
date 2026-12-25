package io.github.fherbreteau.matrix_client.http.okhttp;

import okio.ForwardingSource;
import java.io.IOException;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import io.github.fherbreteau.matrix_client.core.transport.Response;
import okhttp3.Interceptor;
import okhttp3.MediaType;
import okhttp3.ResponseBody;
import okio.BufferedSource;
import okio.Okio;
import okio.Source;
import okio.Timeout;
import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import io.github.fherbreteau.matrix_client.core.transport.StreamingRequest;
import io.github.fherbreteau.matrix_client.core.transport.StreamingResponse;
import java.nio.file.Path;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.io.TempDir;
import okhttp3.Cache;
import okhttp3.OkHttpClient;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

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
import okio.Buffer;

class OkHttpTransportTest {

    @Test
    void mapsRequestsAndResponsesAndRegistersWithServiceLoader() throws Exception {
        try (MockWebServer server = new MockWebServer(); OkHttpTransport transport = new OkHttpTransport()) {
            server.enqueue(new MockResponse().setResponseCode(200).addHeader("X-Repeated", "first")
                    .addHeader("X-Repeated", "second").setBody("{\"ok\":true}"));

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
        try (MockWebServer server = new MockWebServer();
                OkHttpTransport transport = new OkHttpTransport();
                Buffer buffer = new Buffer()) {
            byte[] bytes = { 0, 1, 2, (byte) 255 };
            server.enqueue(new MockResponse().setBody(buffer.write(bytes)));

            var response = transport
                    .execute(new Request(Method.PUT, server.url("/media").uri(), Map.of(), null, bytes));

            assertThat(server.takeRequest().getBody().readByteArray()).containsExactly(bytes);
            assertThat(response.body()).isNull();
            assertThat(response.binaryBody()).containsExactly(bytes);
        }
    }

    @Test
    void executesAsynchronouslyAndConvertsConnectionFailures() throws Exception {
        try (MockWebServer server = new MockWebServer(); OkHttpTransport transport = new OkHttpTransport()) {
            server.enqueue(new MockResponse().setBody("ok"));
            assertThat(
                    transport.executeAsync(new Request(Method.GET, server.url("/").uri(), Map.of(), null)).get().body())
                    .isEqualTo("ok");
        }

        try (OkHttpTransport transport = new OkHttpTransport()) {
            Request request = new Request(Method.GET, URI.create("http://127.0.0.1:1/unreachable"), Map.of(), null);
            assertThatExceptionOfType(TransportMatrixException.class).isThrownBy(() -> transport.execute(request));
        }
    }

    @Test
    void mapsTextAndInvalidUtf8Responses() throws Exception {
        try (MockWebServer server = new MockWebServer();
                OkHttpTransport transport = new OkHttpTransport();
                Buffer buffer = new Buffer()) {
            server.enqueue(new MockResponse().addHeader("Content-Type", "text/plain; charset=utf-8").setBody("plain"));
            server.enqueue(new MockResponse().addHeader("Content-Type", "application/octet-stream")
                    .setBody(buffer.write(new byte[] { (byte) 0xff })));
            server.enqueue(new MockResponse().setBody("utf8 without content type"));

            var text = transport.execute(new Request(Method.GET, server.url("/text").uri(), Map.of(), null));
            var binary = transport.execute(new Request(Method.GET, server.url("/binary").uri(), Map.of(), null));
            var inferredText = transport
                    .execute(new Request(Method.GET, server.url("/inferred").uri(), Map.of(), null));

            assertThat(text.body()).isEqualTo("plain");
            assertThat(binary.body()).isNull();
            assertThat(binary.binaryBody()).containsExactly((byte) 0xff);
            assertThat(inferredText.body()).isEqualTo("utf8 without content type");
        }
    }

    @Test
    void handlesAsynchronousFailureAndCancellation() throws Exception {
        try (MockWebServer server = new MockWebServer(); OkHttpTransport transport = new OkHttpTransport()) {
            server.enqueue(new MockResponse().setSocketPolicy(okhttp3.mockwebserver.SocketPolicy.DISCONNECT_AT_START));
            Request failedRequest = new Request(Method.GET, server.url("/failure").uri(), Map.of(), null);
            var failed = transport.executeAsync(failedRequest);
            assertThatExceptionOfType(java.util.concurrent.ExecutionException.class).isThrownBy(failed::get)
                    .withCauseInstanceOf(TransportMatrixException.class);

            server.enqueue(new MockResponse().setSocketPolicy(okhttp3.mockwebserver.SocketPolicy.NO_RESPONSE));
            var cancelled = transport
                    .executeAsync(new Request(Method.GET, server.url("/cancel").uri(), Map.of(), null));
            assertThat(cancelled.cancel(true)).isTrue();
            assertThat(cancelled.isCancelled()).isTrue();
        }
    }

    @Test
    void mapsPatchAndDeleteMethods() throws Exception {
        try (MockWebServer server = new MockWebServer(); OkHttpTransport transport = new OkHttpTransport()) {
            server.enqueue(new MockResponse().setBody("patched"));
            server.enqueue(new MockResponse().setBody("deleted"));

            assertThat(transport.execute(new Request(Method.PATCH, server.url("/patch").uri(), Map.of(), "{}")).body())
                    .isEqualTo("patched");
            assertThat(
                    transport.execute(new Request(Method.DELETE, server.url("/delete").uri(), Map.of(), null)).body())
                    .isEqualTo("deleted");
            assertThat(server.takeRequest().getMethod()).isEqualTo("PATCH");
            assertThat(server.takeRequest().getMethod()).isEqualTo("DELETE");
        }
    }

    @Test
    void rejectsRelativeUrlsAndNullClient() {
        try (OkHttpTransport transport = new OkHttpTransport()) {
            Request relativeRequest = new Request(Method.GET, URI.create("/relative"), Map.of(), null);
            assertThatExceptionOfType(IllegalArgumentException.class)
                    .isThrownBy(() -> transport.execute(relativeRequest));
        }
        assertThatExceptionOfType(NullPointerException.class).isThrownBy(() -> new OkHttpTransport(null));
    }

    @Test
    void closeReleasesTheResourcesOfAnInjectedClient(@TempDir Path directory) throws Exception {
        try (MockWebServer server = new MockWebServer()) {
            OkHttpClient client = new OkHttpClient.Builder().cache(new Cache(directory.toFile(), 1024)).build();
            OkHttpTransport transport = new OkHttpTransport(client);
            server.enqueue(new MockResponse().setBody("ok"));
            transport.execute(new Request(Method.GET, server.url("/").uri(), Map.of(), null));
            assertThat(client.connectionPool().connectionCount()).isEqualTo(1);

            transport.close();
            transport.close();

            assertThat(client.dispatcher().executorService().isShutdown()).isTrue();
            assertThat(client.connectionPool().connectionCount()).isZero();
            assertThat(client.cache().isClosed()).isTrue();
        }
    }

    @Test
    void closesTheDiscoveredTransport() {
        Transport transport = ServiceLoader.load(Transport.class).findFirst().orElseThrow();
        Request request = new Request(Method.GET, URI.create("http://127.0.0.1:1/"), Map.of(), null);

        transport.close();

        assertThat(transport.executeAsync(request)).failsWithin(10, TimeUnit.SECONDS);
    }

    @Test
    void streamsUploadsAndDownloads() throws Exception {
        try (MockWebServer server = new MockWebServer();
                OkHttpTransport transport = new OkHttpTransport();
                InputStream body = new ByteArrayInputStream("hello".getBytes(StandardCharsets.UTF_8))) {
            server.enqueue(new MockResponse().setBody("first"));
            server.enqueue(new MockResponse().setBody("second"));
            server.enqueue(new MockResponse().setResponseCode(204));

            assertThat(transport.supportsStreaming()).isTrue();
            try (StreamingResponse response = transport
                    .executeStreaming(new StreamingRequest(Method.POST, server.url("/").uri(), Map.of(), body, -1))) {
                assertThat(response.body().readAllBytes()).asString(StandardCharsets.UTF_8).isEqualTo("first");
            }
            try (StreamingResponse response = transport
                    .executeStreamingAsync(new StreamingRequest(Method.PUT, server.url("/").uri(), Map.of(), null, -1))
                    .get(10, TimeUnit.SECONDS)) {
                assertThat(response.body().read()).isEqualTo('s');
            }
            try (StreamingResponse response = transport
                    .executeStreaming(new StreamingRequest(Method.DELETE, server.url("/").uri(), Map.of(), null, -1))) {
                assertThat(response.body().read()).isEqualTo(-1);
            }
            assertThat(server.takeRequest().getBody().readUtf8()).isEqualTo("hello");
        }
    }

    @Test
    void sendsAnEmptyStreamedBody() throws Exception {
        try (MockWebServer server = new MockWebServer();
                OkHttpTransport transport = new OkHttpTransport();
                InputStream body = InputStream.nullInputStream()) {
            server.enqueue(new MockResponse().setBody("ok"));

            transport.executeStreaming(new StreamingRequest(Method.POST, server.url("/").uri(), Map.of(), body, 0))
                    .close();

            assertThat(server.takeRequest().getBodySize()).isZero();
        }
    }

    @Test
    void reportsStreamingFailures() {
        StreamingRequest request = new StreamingRequest(Method.GET, URI.create("http://127.0.0.1:1/"), null, null, -1);
        StreamingRequest relative = new StreamingRequest(Method.GET, URI.create("/relative"), null, null, -1);
        try (OkHttpTransport transport = new OkHttpTransport()) {
            assertThatExceptionOfType(TransportMatrixException.class)
                    .isThrownBy(() -> transport.executeStreaming(request));
            assertThat(transport.executeStreamingAsync(request)).failsWithin(10, TimeUnit.SECONDS);
            assertThatExceptionOfType(IllegalArgumentException.class)
                    .isThrownBy(() -> transport.executeStreaming(relative));
        }
    }

    @Test
    void reportsAnAsynchronousBodyThatCannotBeRead() throws Exception {
        Interceptor unreadable = chain -> chain.proceed(chain.request()).newBuilder().body(unreadableBody()).build();
        try (MockWebServer server = new MockWebServer();
                OkHttpTransport transport = new OkHttpTransport(
                        new OkHttpClient.Builder().addInterceptor(unreadable).build())) {
            server.enqueue(new MockResponse().setBody("ok"));

            assertThat(transport.executeAsync(new Request(Method.GET, server.url("/").uri(), Map.of(), null)))
                    .failsWithin(10, TimeUnit.SECONDS).withThrowableThat()
                    .withCauseInstanceOf(TransportMatrixException.class);
        }
    }

    private static ResponseBody unreadableBody() {
        Source source = new Source() {
            @Override
            public long read(okio.Buffer sink, long byteCount) throws IOException {
                throw new IOException("unreadable");
            }

            @Override
            public Timeout timeout() {
                return Timeout.NONE;
            }

            @Override
            public void close() {
                // Nothing to close
            }
        };
        BufferedSource buffered = Okio.buffer(source);
        return ResponseBody.create(buffered, (MediaType) null, -1);
    }

    @Test
    void releasesResponsesArrivingAfterCancellation() throws Exception {
        CountDownLatch mapping = new CountDownLatch(2);
        CountDownLatch cancelled = new CountDownLatch(1);
        CountDownLatch closed = new CountDownLatch(2);
        // Cancels while the transport is mapping a response the client has already returned
        Interceptor hold = chain -> chain.proceed(chain.request()).newBuilder()
                .body(heldBody(mapping, cancelled, closed)).build();
        try (MockWebServer server = new MockWebServer();
                OkHttpTransport transport = new OkHttpTransport(
                        new OkHttpClient.Builder().addInterceptor(hold).build())) {
            server.enqueue(new MockResponse().setBody("late"));
            server.enqueue(new MockResponse().setBody("late"));
            CompletableFuture<Response> buffered = transport
                    .executeAsync(new Request(Method.GET, server.url("/").uri(), Map.of(), null));
            CompletableFuture<StreamingResponse> streamed = transport
                    .executeStreamingAsync(new StreamingRequest(Method.GET, server.url("/").uri(), Map.of(), null, -1));
            assertThat(mapping.await(10, TimeUnit.SECONDS)).isTrue();

            assertThat(buffered.cancel(true)).isTrue();
            assertThat(streamed.cancel(true)).isTrue();
            cancelled.countDown();

            assertThat(closed.await(10, TimeUnit.SECONDS)).isTrue();
        }
    }

    /** Body whose source is only handed out once the call was cancelled, and which records its closing. */
    private static ResponseBody heldBody(CountDownLatch mapping, CountDownLatch cancelled, CountDownLatch closed) {
        BufferedSource source = Okio.buffer(new ForwardingSource(new okio.Buffer()) {
            @Override
            public void close() {
                closed.countDown();
            }
        });
        return new ResponseBody() {
            @Override
            public MediaType contentType() {
                return null;
            }

            @Override
            public long contentLength() {
                return -1;
            }

            @Override
            public BufferedSource source() {
                mapping.countDown();
                try {
                    cancelled.await(10, TimeUnit.SECONDS);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
                return source;
            }
        };
    }

    @Test
    void sendsAnEmptyBodyForStreamingMethodsRequiringOne() throws Exception {
        try (MockWebServer server = new MockWebServer(); OkHttpTransport transport = new OkHttpTransport()) {
            for (Method method : new Method[] { Method.GET, Method.POST, Method.PUT, Method.PATCH }) {
                server.enqueue(new MockResponse().setBody("ok"));

                transport.executeStreaming(new StreamingRequest(method, server.url("/").uri(), Map.of(), null, -1))
                        .close();

                assertThat(server.takeRequest().getBodySize()).isZero();
            }
        }
    }

    @Test
    void followsMediaRedirects() throws Exception {
        try (MockWebServer server = new MockWebServer(); OkHttpTransport transport = new OkHttpTransport()) {
            for (int i = 0; i < 4; i++) {
                server.enqueue(new MockResponse().setResponseCode(307).addHeader("Location", "/target"));
                server.enqueue(new MockResponse().setBody("done"));
            }
            URI media = server.url("/_matrix/client/v1/media/download/example.org/id").uri();
            Request request = new Request(Method.GET, media, Map.of("Authorization", "Bearer secret"), null);
            StreamingRequest streaming = new StreamingRequest(Method.GET, media, Map.of(), null, -1);

            assertThat(transport.execute(request).body()).isEqualTo("done");
            assertThat(transport.executeAsync(request).get(10, TimeUnit.SECONDS).body()).isEqualTo("done");
            try (StreamingResponse response = transport.executeStreaming(streaming)) {
                assertThat(response.statusCode()).isEqualTo(200);
            }
            try (StreamingResponse response = transport.executeStreamingAsync(streaming).get(10, TimeUnit.SECONDS)) {
                assertThat(response.statusCode()).isEqualTo(200);
            }
            assertThat(server.getRequestCount()).isEqualTo(8);
        }
    }
}
