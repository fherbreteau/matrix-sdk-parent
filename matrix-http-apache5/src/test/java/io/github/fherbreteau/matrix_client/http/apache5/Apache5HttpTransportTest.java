package io.github.fherbreteau.matrix_client.http.apache5;

import java.io.FilterInputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import org.apache.hc.client5.http.classic.methods.HttpGet;
import org.apache.hc.core5.http.ClassicHttpResponse;
import org.apache.hc.core5.http.HttpResponseInterceptor;
import org.apache.hc.core5.http.io.entity.HttpEntityWrapper;
import org.apache.hc.core5.http.io.entity.StringEntity;
import okhttp3.mockwebserver.SocketPolicy;
import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import io.github.fherbreteau.matrix_client.core.transport.StreamingRequest;
import io.github.fherbreteau.matrix_client.core.transport.StreamingResponse;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import org.apache.hc.client5.http.impl.async.CloseableHttpAsyncClient;
import org.apache.hc.client5.http.impl.async.HttpAsyncClients;
import org.apache.hc.core5.http.HttpRequestInterceptor;
import org.apache.hc.core5.reactor.IOReactorStatus;
import io.github.fherbreteau.matrix_client.core.transport.Response;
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

    @Test
    void closesBothInjectedClientsAndCanBeClosedTwice() throws Exception {
        try (MockWebServer server = new MockWebServer()) {
            CloseableHttpClient client = HttpClients.createDefault();
            CloseableHttpAsyncClient asyncClient = HttpAsyncClients.createDefault();
            Apache5HttpTransport transport = new Apache5HttpTransport(client, asyncClient);
            Request request = new Request(Method.GET, server.url("/").uri(), Map.of(), null);
            server.enqueue(new MockResponse().setBody("ok"));
            // The reactor starts on another thread: only a response proves that it is running
            assertThat(transport.executeAsync(request)).succeedsWithin(10, TimeUnit.SECONDS);
            assertThat(asyncClient.getStatus()).isEqualTo(IOReactorStatus.ACTIVE);

            transport.close();
            transport.close();

            assertThat(asyncClient.getStatus()).isEqualTo(IOReactorStatus.SHUT_DOWN);
            HttpGet get = new HttpGet(request.url());
            assertThatExceptionOfType(IllegalStateException.class)
                    .isThrownBy(() -> client.execute(get, response -> null));
            assertThat(transport.executeAsync(request)).failsWithin(10, TimeUnit.SECONDS);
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
    void usesTheAsynchronousClientForBufferedAsynchronousCalls() throws Exception {
        try (MockWebServer server = new MockWebServer();
                Apache5HttpTransport transport = new Apache5HttpTransport(
                        HttpClients.custom().addRequestInterceptorFirst(mark("classic")).build(),
                        HttpAsyncClients.custom().addRequestInterceptorFirst(mark("async")).build())) {
            server.enqueue(new MockResponse().setBody("ok"));
            server.enqueue(new MockResponse().setBody("ok"));
            Request request = new Request(Method.POST, server.url("/").uri(), Map.of(), "{}");

            transport.execute(request);
            CompletableFuture<Response> async = transport.executeAsync(request);
            // Dependent actions must not run on an I/O reactor thread
            assertThat(async.thenApplyAsync(Response::body, Runnable::run).get(10, TimeUnit.SECONDS)).isEqualTo("ok");

            assertThat(server.takeRequest().getHeader("X-Client")).isEqualTo("classic");
            RecordedRequest recorded = server.takeRequest();
            assertThat(recorded.getHeader("X-Client")).isEqualTo("async");
            assertThat(recorded.getHeader("Content-Type")).startsWith("application/json");
            assertThat(recorded.getBody().readUtf8()).isEqualTo("{}");
        }
    }

    @Test
    void usesTheOnlyInjectedClientForAsynchronousCalls() throws Exception {
        try (MockWebServer server = new MockWebServer();
                Apache5HttpTransport transport = new Apache5HttpTransport(
                        HttpClients.custom().addRequestInterceptorFirst(mark("classic")).build())) {
            server.enqueue(new MockResponse().setBody("ok"));

            transport.executeAsync(new Request(Method.GET, server.url("/").uri(), Map.of(), null)).get(10,
                    TimeUnit.SECONDS);

            assertThat(server.takeRequest().getHeader("X-Client")).isEqualTo("classic");
        }
    }

    private static HttpRequestInterceptor mark(String client) {
        return (request, entity, context) -> request.addHeader("X-Client", client);
    }

    @Test
    void streamsUploadsAndDownloads() throws Exception {
        try (MockWebServer server = new MockWebServer();
                Apache5HttpTransport transport = new Apache5HttpTransport();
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
                Apache5HttpTransport transport = new Apache5HttpTransport();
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
        try (Apache5HttpTransport transport = new Apache5HttpTransport()) {
            assertThatExceptionOfType(TransportMatrixException.class)
                    .isThrownBy(() -> transport.executeStreaming(request));
            assertThat(transport.executeStreamingAsync(request)).failsWithin(10, TimeUnit.SECONDS);
            assertThatExceptionOfType(IllegalArgumentException.class)
                    .isThrownBy(() -> transport.executeStreaming(relative));
        }
    }

    @Test
    void reportsAndCancelsAsynchronousRequests() throws Exception {
        try (MockWebServer server = new MockWebServer(); Apache5HttpTransport transport = new Apache5HttpTransport()) {
            server.enqueue(new MockResponse().setSocketPolicy(SocketPolicy.NO_RESPONSE));
            Request unreachable = new Request(Method.GET, URI.create("http://127.0.0.1:1/"), Map.of(), null);
            Request relative = new Request(Method.GET, URI.create("/relative"), Map.of(), null);

            assertThat(transport.executeAsync(unreachable)).failsWithin(10, TimeUnit.SECONDS).withThrowableThat()
                    .withCauseInstanceOf(TransportMatrixException.class);
            assertThatExceptionOfType(IllegalArgumentException.class)
                    .isThrownBy(() -> transport.executeAsync(relative));
            CompletableFuture<Response> pending = transport
                    .executeAsync(new Request(Method.GET, server.url("/").uri(), Map.of(), null));
            assertThat(server.takeRequest(10, TimeUnit.SECONDS)).isNotNull();
            assertThat(pending.cancel(true)).isTrue();
        }
    }

    @Test
    void sendsBinaryBodiesAsynchronously() throws Exception {
        try (MockWebServer server = new MockWebServer(); Apache5HttpTransport transport = new Apache5HttpTransport()) {
            server.enqueue(new MockResponse().setResponseCode(204));

            Response response = transport
                    .executeAsync(new Request(Method.PUT, server.url("/").uri(), Map.of(), null, new byte[] { 7 }))
                    .get(10, TimeUnit.SECONDS);

            assertThat(response.binaryBody()).isNull();
            assertThat(server.takeRequest().getBody().readByteArray()).containsExactly(7);
        }
    }

    @Test
    void reportsAResponseBodyThatCannotBeOpened() throws Exception {
        HttpResponseInterceptor unreadable = (response, entity, context) -> ((ClassicHttpResponse) response)
                .setEntity(new HttpEntityWrapper(new StringEntity("body")) {
                    @Override
                    public InputStream getContent() throws IOException {
                        throw new IOException("unreadable");
                    }
                });
        try (MockWebServer server = new MockWebServer();
                Apache5HttpTransport transport = new Apache5HttpTransport(
                        HttpClients.custom().addResponseInterceptorLast(unreadable).build())) {
            server.enqueue(new MockResponse().setBody("ok"));
            StreamingRequest request = new StreamingRequest(Method.GET, server.url("/").uri(), Map.of(), null, -1);

            assertThatExceptionOfType(TransportMatrixException.class)
                    .isThrownBy(() -> transport.executeStreaming(request));
        }
    }

    @Test
    void releasesAResponseArrivingAfterCancellation() throws Exception {
        CountDownLatch mapping = new CountDownLatch(1);
        CountDownLatch cancelled = new CountDownLatch(1);
        CountDownLatch closed = new CountDownLatch(1);
        InputStream body = new FilterInputStream(InputStream.nullInputStream()) {
            @Override
            public void close() {
                closed.countDown();
            }
        };
        // Cancels while the transport is mapping a response the client has already returned
        HttpResponseInterceptor hold = (response, entity, context) -> ((ClassicHttpResponse) response)
                .setEntity(new HttpEntityWrapper(new StringEntity("late")) {
                    @Override
                    public InputStream getContent() {
                        mapping.countDown();
                        try {
                            cancelled.await(10, TimeUnit.SECONDS);
                        } catch (InterruptedException e) {
                            Thread.currentThread().interrupt();
                        }
                        return body;
                    }
                });
        try (MockWebServer server = new MockWebServer();
                Apache5HttpTransport transport = new Apache5HttpTransport(
                        HttpClients.custom().addResponseInterceptorLast(hold).build())) {
            server.enqueue(new MockResponse().setBody("late"));
            CompletableFuture<StreamingResponse> future = transport
                    .executeStreamingAsync(new StreamingRequest(Method.GET, server.url("/").uri(), Map.of(), null, -1));
            assertThat(mapping.await(10, TimeUnit.SECONDS)).isTrue();

            assertThat(future.cancel(true)).isTrue();
            cancelled.countDown();

            assertThat(closed.await(10, TimeUnit.SECONDS)).isTrue();
        }
    }

    @Test
    void failsAsynchronousCallsOfAClosedClassicOnlyTransport() {
        Apache5HttpTransport transport = new Apache5HttpTransport(HttpClients.createDefault());
        transport.close();
        Request request = new Request(Method.GET, URI.create("http://127.0.0.1:1/"), Map.of(), null);

        assertThatExceptionOfType(ExecutionException.class)
                .isThrownBy(() -> transport.executeAsync(request).get(10, TimeUnit.SECONDS))
                .withCauseInstanceOf(TransportMatrixException.class);
    }

    @Test
    void reportsAsynchronousClientFailures() {
        CloseableHttpClient client = HttpClients.createDefault();
        Apache5HttpTransport transport = new Apache5HttpTransport(client, new BrokenAsyncClient());
        Request request = new Request(Method.GET, URI.create("http://127.0.0.1:1/"), Map.of(), null);

        assertThat(transport.executeAsync(request)).failsWithin(10, TimeUnit.SECONDS).withThrowableThat()
                .withCauseInstanceOf(TransportMatrixException.class);
        assertThatExceptionOfType(UncheckedIOException.class).isThrownBy(transport::close);
    }

    @Test
    void followsMediaRedirects() throws Exception {
        try (MockWebServer server = new MockWebServer(); Apache5HttpTransport transport = new Apache5HttpTransport()) {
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

    @Test
    void followsMediaRedirectsWithAnInjectedClient() throws Exception {
        try (MockWebServer server = new MockWebServer();
                Apache5HttpTransport transport = new Apache5HttpTransport(HttpClients.createDefault())) {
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
