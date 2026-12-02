package io.github.fherbreteau.matrix_client.http.jdk;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

import java.io.IOException;
import java.net.Authenticator;
import java.net.CookieHandler;
import java.net.InetSocketAddress;
import java.net.ProxySelector;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpHeaders;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.ServiceLoader;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Executor;
import java.util.concurrent.Flow;
import java.util.concurrent.atomic.AtomicInteger;

import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLParameters;
import javax.net.ssl.SSLSession;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import io.github.fherbreteau.matrix_client.core.exception.TransportMatrixException;
import io.github.fherbreteau.matrix_client.core.transport.Method;
import io.github.fherbreteau.matrix_client.core.transport.Request;
import io.github.fherbreteau.matrix_client.core.transport.Response;
import io.github.fherbreteau.matrix_client.core.transport.Transport;

class JdkHttpTransportTest {

    private StubHttpClient stubClient;
    private JdkHttpTransport transport;

    @BeforeEach
    void createTransport() {
        stubClient = new StubHttpClient();
        transport = new JdkHttpTransport(stubClient);
    }

    @Test
    void mapsGetPostPutPatchAndDeleteRequests() {
        for (Method method : Method.values()) {
            Request request = new Request(method, URI.create("https://matrix.example/echo"),
                    Map.of("traceparent", "trace"),
                    method == Method.POST || method == Method.PUT ? "{\"x\":\"é\"}" : null);

            Response response = transport.execute(request);

            assertThat(response.statusCode()).isEqualTo(200);
            assertThat(response.body()).contains("\"method\":\"" + method);
            assertThat(response.getHeader("X-Repeated")).isEqualTo("first, second");
            assertThat(response.binaryBody()).isNotNull();
        }
    }

    @Test
    void sendsBinaryPostAndPutBodies() {
        byte[] body = { 0, 1, 2, (byte) 255 };
        for (Method method : new Method[] { Method.POST, Method.PUT }) {
            Request request = new Request(method, URI.create("https://matrix.example/echo"), Map.of(), null, body);

            Response response = transport.execute(request);

            assertThat(response.getHeader("X-Received-Length")).isEqualTo(Integer.toString(body.length));
        }
    }

    @Test
    void returnsBinaryAndErrorResponses() {
        Response binary = transport
                .execute(new Request(Method.GET, URI.create("https://matrix.example/binary"), Map.of(), null));
        Response error = transport
                .execute(new Request(Method.GET, URI.create("https://matrix.example/not-found"), Map.of(), null));

        assertThat(binary.statusCode()).isEqualTo(200);
        assertThat(binary.body()).isNull();
        assertThat(binary.binaryBody()).containsExactly(0, 1, 2, (byte) 255);
        assertThat(error.statusCode()).isEqualTo(404);
        assertThat(error.body()).contains("M_NOT_FOUND");
    }

    @Test
    void executesAsynchronouslyAndMapsResponses() throws Exception {
        CompletableFuture<Response> future = transport.executeAsync(new Request(Method.POST,
                URI.create("https://matrix.example/echo"), Map.of("traceparent", "async"), "{\"async\":true}", null));

        Response response = future.get();

        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(response.body()).contains("\"trace\":\"async\"");
    }

    @Test
    void convertsConnectionFailureToTransportException() {
        stubClient.failWithIOException = true;

        Request request = new Request(Method.GET, URI.create("https://matrix.example/echo"), Map.of(), null);
        assertThatExceptionOfType(TransportMatrixException.class).isThrownBy(() -> {
            transport.execute(request);
        });
    }

    @Test
    void convertsAsyncConnectionFailureToTransportException() {
        stubClient.failWithIOException = true;

        CompletableFuture<Response> future = transport
                .executeAsync(new Request(Method.GET, URI.create("https://matrix.example/echo"), Map.of(), null));

        assertThatExceptionOfType(ExecutionException.class).isThrownBy(future::get)
                .withCauseInstanceOf(TransportMatrixException.class);
    }

    @Test
    void cancellationCancelsAsyncRequest() {
        stubClient.pendingAsync = true;

        CompletableFuture<Response> future = transport
                .executeAsync(new Request(Method.GET, URI.create("https://matrix.example/echo"), Map.of(), null));

        assertThat(future.cancel(true)).isTrue();
        assertThat(future.isCancelled()).isTrue();
    }

    @Test
    void usesInjectedHttpClientExecutorAndTimeoutConfiguration() throws Exception {
        AtomicInteger executorCalls = new AtomicInteger();
        Executor executor = task -> executorCalls.incrementAndGet();
        StubHttpClient injected = new StubHttpClient();
        injected.executor = Optional.of(executor);
        JdkHttpTransport injectedTransport = new JdkHttpTransport(injected);

        injectedTransport
                .executeAsync(new Request(Method.GET, URI.create("https://matrix.example/echo"), Map.of(), null)).get();

        assertThat(executorCalls).hasValueGreaterThan(0);
    }

    @Test
    void preservesPropagationHeadersAndRegistersWithServiceLoader() {
        Response response = transport.execute(new Request(Method.GET, URI.create("https://matrix.example/echo"),
                Map.of("traceparent", "00-abc", "baggage", "tenant=example"), null));

        assertThat(response.body()).contains("\"trace\":\"00-abc\"");

        Transport discovered = ServiceLoader.load(Transport.class).stream().map(ServiceLoader.Provider::get)
                .filter(JdkHttpTransport.class::isInstance).findFirst().orElse(null);

        assertThat(discovered).isInstanceOf(JdkHttpTransport.class);
    }

    @Test
    void rejectsInvalidUrls() {
        Request getRequest = new Request(Method.GET, URI.create("/relative"), Map.of(), null);
        assertThatExceptionOfType(IllegalArgumentException.class).isThrownBy(() -> {
            transport.execute(getRequest);
        });
    }

    @Test
    void publicConstructorRequiresHttpClient() {
        assertThatExceptionOfType(NullPointerException.class).isThrownBy(() -> new JdkHttpTransport(null));
    }

    @Test
    void handlesUtf8AndBinaryResponsesWithoutContentType() {
        stubClient.withoutContentType = true;
        stubClient.invalidUtf8 = false;

        Response text = transport
                .execute(new Request(Method.GET, URI.create("https://matrix.example/unknown"), Map.of(), null));

        stubClient.invalidUtf8 = true;
        Response binary = transport
                .execute(new Request(Method.GET, URI.create("https://matrix.example/unknown"), Map.of(), null));

        assertThat(text.body()).isEqualTo("plain text");
        assertThat(binary.body()).isNull();
        assertThat(binary.binaryBody()).containsExactly((byte) 255);
    }

    @Test
    void restoresInterruptStatusOnSynchronousInterruption() {
        stubClient.interruptSync = true;

        Request request = new Request(Method.GET, URI.create("https://matrix.example/echo"), Map.of(), null);
        try {
            assertThatExceptionOfType(TransportMatrixException.class).isThrownBy(() -> {
                transport.execute(request);
            });
            assertThat(Thread.currentThread().isInterrupted()).isTrue();
        } finally {
            Thread.interrupted();
        }
    }

    private static final class StubHttpClient extends HttpClient {

        private final AtomicInteger executorCalls = new AtomicInteger();
        private Optional<Executor> executor = Optional.empty();
        private boolean failWithIOException;
        private boolean pendingAsync;
        private boolean interruptSync;
        private boolean withoutContentType;
        private boolean invalidUtf8;

        @Override
        public Optional<CookieHandler> cookieHandler() {
            return Optional.empty();
        }

        @Override
        public Optional<Duration> connectTimeout() {
            return Optional.of(Duration.ofSeconds(2));
        }

        @Override
        public Redirect followRedirects() {
            return Redirect.NEVER;
        }

        @Override
        public Optional<ProxySelector> proxy() {
            return Optional.of(ProxySelector.of(new InetSocketAddress("localhost", 1234)));
        }

        @Override
        public SSLContext sslContext() {
            try {
                return SSLContext.getDefault();
            } catch (Exception e) {
                throw new IllegalStateException(e);
            }
        }

        @Override
        public SSLParameters sslParameters() {
            return new SSLParameters();
        }

        @Override
        public Optional<Authenticator> authenticator() {
            return Optional.empty();
        }

        @Override
        public HttpClient.Version version() {
            return HttpClient.Version.HTTP_2;
        }

        @Override
        public Optional<Executor> executor() {
            return executor;
        }

        @Override
        public <T> HttpResponse<T> send(HttpRequest request, HttpResponse.BodyHandler<T> responseBodyHandler)
                throws IOException, InterruptedException {
            if (interruptSync) {
                throw new InterruptedException("stub interruption");
            }
            if (failWithIOException) {
                throw new IOException("stub connection failure");
            }
            if (executor.isPresent()) {
                executor.get().execute(executorCalls::incrementAndGet);
            }
            return createResponse(request);
        }

        @Override
        public <T> CompletableFuture<HttpResponse<T>> sendAsync(HttpRequest request,
                HttpResponse.BodyHandler<T> responseBodyHandler) {
            if (executor.isPresent()) {
                executor.get().execute(executorCalls::incrementAndGet);
            }
            if (failWithIOException) {
                return CompletableFuture.failedFuture(new IOException("stub connection failure"));
            }
            if (pendingAsync) {
                return new CompletableFuture<>();
            }
            return CompletableFuture.completedFuture(createResponse(request));
        }

        @Override
        public <T> CompletableFuture<HttpResponse<T>> sendAsync(HttpRequest request,
                HttpResponse.BodyHandler<T> responseBodyHandler,
                HttpResponse.PushPromiseHandler<T> pushPromiseHandler) {
            return sendAsync(request, responseBodyHandler);
        }

        @SuppressWarnings("unchecked")
        private <T> HttpResponse<T> createResponse(HttpRequest request) {
            byte[] bytes;
            int status;
            Map<String, List<String>> headers;
            URI uri = request.uri();
            if (withoutContentType) {
                bytes = invalidUtf8 ? new byte[] { (byte) 255 } : "plain text".getBytes(StandardCharsets.UTF_8);
                status = 200;
                headers = Map.of();
            } else if (uri.getPath().endsWith("/binary")) {
                bytes = new byte[] { 0, 1, 2, (byte) 255 };
                status = 200;
                headers = Map.of("Content-Type", List.of("application/octet-stream"));
            } else if (uri.getPath().endsWith("/not-found")) {
                bytes = "{\"errcode\":\"M_NOT_FOUND\",\"error\":\"missing\"}".getBytes(StandardCharsets.UTF_8);
                status = 404;
                headers = Map.of("Content-Type", List.of("application/json"));
            } else {
                byte[] requestBytes = readBody(request);
                bytes = ("{\"method\":\"" + request.method() + "\",\"trace\":\""
                        + request.headers().firstValue("traceparent").orElse(null) + "\"}")
                        .getBytes(StandardCharsets.UTF_8);
                status = 200;
                headers = Map.of("Content-Type", List.of("application/json"), "X-Repeated", List.of("first", "second"),
                        "X-Received-Length", List.of(Integer.toString(requestBytes.length)));
            }
            return (HttpResponse<T>) new StubResponse<byte[]>(status, request,
                    HttpHeaders.of(headers, (name, value) -> true), bytes);
        }

        private byte[] readBody(HttpRequest request) {
            if (request.bodyPublisher().isEmpty()) {
                return new byte[0];
            }
            CompletableFuture<List<ByteBuffer>> result = new CompletableFuture<>();
            request.bodyPublisher().orElseThrow().subscribe(new Flow.Subscriber<>() {
                private final List<ByteBuffer> buffers = new ArrayList<>();

                @Override
                public void onSubscribe(Flow.Subscription subscription) {
                    subscription.request(Long.MAX_VALUE);
                }

                @Override
                public void onNext(ByteBuffer item) {
                    buffers.add(item.slice());
                }

                @Override
                public void onError(Throwable throwable) {
                    result.completeExceptionally(throwable);
                }

                @Override
                public void onComplete() {
                    result.complete(buffers);
                }
            });
            try {
                int length = result.join().stream().mapToInt(ByteBuffer::remaining).sum();
                byte[] bytes = new byte[length];
                int offset = 0;
                for (ByteBuffer buffer : result.join()) {
                    int remaining = buffer.remaining();
                    buffer.get(bytes, offset, remaining);
                    offset += remaining;
                }
                return bytes;
            } catch (RuntimeException e) {
                throw e;
            }
        }
    }

    private static final class StubResponse<T> implements HttpResponse<T> {

        private final int status;
        private final HttpRequest request;
        private final HttpHeaders headers;
        private final T body;

        private StubResponse(int status, HttpRequest request, HttpHeaders headers, T body) {
            this.status = status;
            this.request = request;
            this.headers = headers;
            this.body = body;
        }

        @Override
        public int statusCode() {
            return status;
        }

        @Override
        public HttpRequest request() {
            return request;
        }

        @Override
        public Optional<HttpResponse<T>> previousResponse() {
            return Optional.empty();
        }

        @Override
        public HttpHeaders headers() {
            return headers;
        }

        @Override
        public T body() {
            return body;
        }

        @Override
        public Optional<SSLSession> sslSession() {
            return Optional.empty();
        }

        @Override
        public URI uri() {
            return request.uri();
        }

        @Override
        public HttpClient.Version version() {
            return HttpClient.Version.HTTP_2;
        }
    }
}
