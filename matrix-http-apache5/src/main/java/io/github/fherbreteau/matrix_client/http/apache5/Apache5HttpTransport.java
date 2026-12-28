package io.github.fherbreteau.matrix_client.http.apache5;

import java.net.URISyntaxException;
import java.util.Optional;
import io.github.fherbreteau.matrix_client.core.transport.MediaRedirects;
import java.io.IOException;
import java.io.InputStream;
import java.io.InterruptedIOException;
import java.io.UncheckedIOException;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;
import java.util.function.Supplier;

import org.apache.hc.client5.http.async.methods.SimpleHttpRequest;
import org.apache.hc.client5.http.async.AsyncExecChain;
import org.apache.hc.client5.http.async.AsyncExecRuntime;
import org.apache.hc.client5.http.async.methods.SimpleHttpResponse;
import org.apache.hc.client5.http.classic.methods.HttpUriRequestBase;
import org.apache.hc.client5.http.impl.async.CloseableHttpAsyncClient;
import org.apache.hc.client5.http.impl.async.HttpAsyncClients;
import org.apache.hc.client5.http.impl.classic.CloseableHttpClient;
import org.apache.hc.client5.http.impl.classic.HttpClients;
import org.apache.hc.client5.http.impl.nio.PoolingAsyncClientConnectionManagerBuilder;
import org.apache.hc.client5.http.nio.AsyncClientConnectionManager;
import org.apache.hc.client5.http.protocol.HttpClientContext;
import org.apache.hc.core5.concurrent.FutureCallback;
import org.apache.hc.core5.http.ClassicHttpResponse;
import org.apache.hc.core5.http.ContentType;
import org.apache.hc.core5.http.Header;
import org.apache.hc.core5.http.HttpEntity;
import org.apache.hc.core5.http.HttpResponse;
import org.apache.hc.core5.http.io.entity.ByteArrayEntity;
import org.apache.hc.core5.http.io.entity.EntityUtils;
import org.apache.hc.core5.http.io.entity.InputStreamEntity;

import io.github.fherbreteau.matrix_client.core.exception.TransportMatrixException;
import io.github.fherbreteau.matrix_client.core.transport.Method;
import io.github.fherbreteau.matrix_client.core.transport.Request;
import io.github.fherbreteau.matrix_client.core.transport.Response;
import io.github.fherbreteau.matrix_client.core.transport.ResponseBodies;
import io.github.fherbreteau.matrix_client.core.transport.ResponseBodyStream;
import io.github.fherbreteau.matrix_client.core.transport.StreamingRequest;
import io.github.fherbreteau.matrix_client.core.transport.StreamingResponse;
import io.github.fherbreteau.matrix_client.core.transport.Transport;

/**
 * HTTP transport implementation backed by Apache HttpClient 5.
 *
 * <p>
 * The no-argument constructor creates a standard client for service-loader discovery. Applications may inject an
 * already configured or externally instrumented clients through {@link #Apache5HttpTransport(CloseableHttpClient)} or
 * {@link #Apache5HttpTransport(CloseableHttpClient, CloseableHttpAsyncClient)}. Injected clients are owned by the
 * transport: {@link #close()} closes them.
 *
 * <p>
 * Buffered asynchronous calls use the asynchronous client when the transport has one. Otherwise, and for streaming
 * calls, the classic client runs on virtual threads owned by the transport.
 *
 * <p>
 * Cancelling a buffered asynchronous call closes its connection. With an injected asynchronous client, HttpClient may
 * ignore a cancellation issued while the connection is being established.
 *
 * <p>
 * Redirects are followed for media downloads and thumbnails only, as described by {@link MediaRedirects}. An injected
 * client configured to follow redirects itself applies its own rules instead.
 *
 * <p>
 * This SDK transport implementation has no direct Matrix specification counterpart.
 */
public final class Apache5HttpTransport implements Transport {

    private static final String REQUEST = "request";
    private static final String HTTP_COMMUNICATION_FAILED = "HTTP communication failed";
    private static final String EXEC_RUNTIME = "matrix.exec-runtime";
    private static final ContentType UTF_8 = ContentType.APPLICATION_JSON.withCharset(StandardCharsets.UTF_8);
    private final CloseableHttpClient client;
    private final CloseableHttpAsyncClient asyncClient;
    private final ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor();

    /** Creates a transport with standard classic and asynchronous Apache HttpClient 5 clients. */
    public Apache5HttpTransport() {
        this(HttpClients.custom().disableRedirectHandling().build(),
                defaultAsyncClient(PoolingAsyncClientConnectionManagerBuilder.create().build()));
    }

    static CloseableHttpAsyncClient defaultAsyncClient(AsyncClientConnectionManager connectionManager) {
        return HttpAsyncClients.custom().setConnectionManager(connectionManager).disableRedirectHandling()
                .addExecInterceptorFirst("matrix-cancellation", (request, entityProducer, scope, chain, callback) -> {
                    keepRuntime(scope);
                    chain.proceed(request, entityProducer, scope, callback);
                }).build();
    }

    @SuppressWarnings("unchecked")
    private static void keepRuntime(AsyncExecChain.Scope scope) {
        Object holder = scope.clientContext.getAttribute(EXEC_RUNTIME);
        if (holder != null) {
            ((AtomicReference<AsyncExecRuntime>) holder).set(scope.execRuntime);
        }
    }

    /**
     * Creates a transport using an externally configured classic client, also used for asynchronous calls.
     *
     * @param client configured HTTP client; it is reused unchanged and closed by {@link #close()}
     * @throws NullPointerException if {@code client} is null
     */
    public Apache5HttpTransport(CloseableHttpClient client) {
        this.client = Objects.requireNonNull(client, "client");
        this.asyncClient = null;
    }

    /**
     * Creates a transport using externally configured classic and asynchronous clients. Configure both alike (proxy,
     * TLS, interceptors, redirects): buffered asynchronous calls use {@code asyncClient}, every other call uses
     * {@code client}.
     *
     * @param client      configured classic client; closed by {@link #close()}
     * @param asyncClient configured asynchronous client, started here if it is not yet; closed by {@link #close()}
     * @throws NullPointerException if an argument is null
     */
    public Apache5HttpTransport(CloseableHttpClient client, CloseableHttpAsyncClient asyncClient) {
        this.client = Objects.requireNonNull(client, "client");
        this.asyncClient = Objects.requireNonNull(asyncClient, "asyncClient");
        asyncClient.start();
    }

    /**
     * Closes the clients of this transport. Pending asynchronous operations are not awaited.
     *
     * @throws UncheckedIOException if a client cannot be closed
     */
    @Override
    public void close() {
        try (client; asyncClient) {
            // Closed in reverse order: asynchronous client, then classic client
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        } finally {
            // Not ExecutorService.close(), which waits for running requests
            executor.shutdown();
        }
    }

    @Override
    public Response execute(Request request) {
        return send(toApacheRequest(request));
    }

    @Override
    public CompletableFuture<Response> executeAsync(Request request) {
        if (asyncClient != null) {
            return sendAsync(request);
        }
        HttpUriRequestBase apacheRequest = toApacheRequest(request);
        return onVirtualThread(apacheRequest, () -> send(apacheRequest), response -> {
        });
    }

    @Override
    public boolean supportsStreaming() {
        return true;
    }

    @Override
    public StreamingResponse executeStreaming(StreamingRequest request) {
        return open(toApacheRequest(request));
    }

    @Override
    public CompletableFuture<StreamingResponse> executeStreamingAsync(StreamingRequest request) {
        HttpUriRequestBase apacheRequest = toApacheRequest(request);
        return onVirtualThread(apacheRequest, () -> open(apacheRequest), StreamingResponse::close);
    }

    private Response send(HttpUriRequestBase apacheRequest) {
        try (var apacheResponse = executeFollowingRedirects(apacheRequest)) {
            HttpEntity entity = apacheResponse.getEntity();
            return toSdkResponse(apacheResponse,
                    entity == null ? null : EntityUtils.toByteArray(entity, Integer.MAX_VALUE));
        } catch (IOException e) {
            throw new TransportMatrixException(HTTP_COMMUNICATION_FAILED, e);
        }
    }

    private StreamingResponse open(HttpUriRequestBase apacheRequest) {
        ClassicHttpResponse response = null;
        try {
            response = executeFollowingRedirects(apacheRequest);
            HttpEntity entity = response.getEntity();
            InputStream body = entity == null ? InputStream.nullInputStream() : entity.getContent();
            return new StreamingResponse(response.getCode(), toHeaders(response.getHeaders()),
                    new ResponseBodyStream(body, response, apacheRequest::cancel));
        } catch (IOException e) {
            apacheRequest.cancel();
            closeAfterFailure(response, e);
            throw new TransportMatrixException(HTTP_COMMUNICATION_FAILED, e);
        }
    }

    /**
     * Sends the request, retargeting it at each followed redirect so that cancelling it always reaches the hop in
     * flight.
     */
    private ClassicHttpResponse executeFollowingRedirects(HttpUriRequestBase apacheRequest) throws IOException {
        for (int hop = 0;; hop++) {
            ClassicHttpResponse response = client.executeOpen(null, apacheRequest, null);
            // A request with a body is not resent
            URI url = apacheRequest.getEntity() == null ? requestUri(apacheRequest) : null;
            Optional<URI> target = url == null ? Optional.empty()
                    : redirectTarget(Method.valueOf(apacheRequest.getMethod()), url, response, hop);
            if (target.isEmpty()) {
                return response;
            }
            EntityUtils.consume(response.getEntity());
            response.close();
            for (Header header : apacheRequest.getHeaders()) {
                if (!MediaRedirects.forwards(header.getName(), url, target.get())) {
                    apacheRequest.removeHeader(header);
                }
            }
            apacheRequest.setUri(target.get());
        }
    }

    private URI requestUri(HttpUriRequestBase apacheRequest) throws IOException {
        try {
            return apacheRequest.getUri();
        } catch (URISyntaxException e) {
            throw new IOException(e);
        }
    }

    private Optional<URI> redirectTarget(Method method, URI url, HttpResponse response, int hop) {
        Header location = response.getFirstHeader("Location");
        return MediaRedirects.target(method, url, response.getCode(), location == null ? null : location.getValue(),
                hop);
    }

    private void closeAfterFailure(ClassicHttpResponse response, IOException failure) {
        if (response != null) {
            try {
                response.close();
            } catch (IOException e) {
                failure.addSuppressed(e);
            }
        }
    }

    private CompletableFuture<Response> sendAsync(Request request) {
        AtomicReference<Runnable> inFlight = new AtomicReference<>();
        // Set before the future is returned, so before it can be cancelled
        CompletableFuture<Response> result = cancellable(() -> inFlight.get().run());
        sendHop(request, 0, inFlight, result);
        return result;
    }

    private void sendHop(Request request, int hop, AtomicReference<Runnable> inFlight,
            CompletableFuture<Response> result) {
        FutureCallback<SimpleHttpResponse> callback = new FutureCallback<>() {
            @Override
            public void completed(SimpleHttpResponse response) {
                dispatch(() -> {
                    try {
                        Optional<Request> redirect = redirect(request, response, hop);
                        if (redirect.isPresent()) {
                            sendHop(redirect.get(), hop + 1, inFlight, result);
                        } else {
                            result.complete(toSdkResponse(response, response.getBodyBytes()));
                        }
                    } catch (RuntimeException e) {
                        result.completeExceptionally(e);
                    }
                });
            }

            @Override
            public void failed(Exception exception) {
                dispatch(() -> result.completeExceptionally(toTransportFailure(exception)));
            }

            @Override
            public void cancelled() {
                dispatch(() -> result.completeExceptionally(
                        toTransportFailure(new InterruptedIOException("Request cancelled by the client"))));
            }
        };
        try {
            AtomicReference<AsyncExecRuntime> runtime = new AtomicReference<>();
            HttpClientContext context = HttpClientContext.create();
            context.setAttribute(EXEC_RUNTIME, runtime);
            Future<SimpleHttpResponse> exchange = asyncClient.execute(toSimpleRequest(request), context, callback);
            inFlight.set(() -> abort(exchange, runtime.get()));
        } catch (IllegalArgumentException e) {
            // An invalid request of the caller is reported synchronously, like the other providers
            if (hop == 0) {
                throw e;
            }
            result.completeExceptionally(toTransportFailure(e));
        } catch (RuntimeException e) {
            result.completeExceptionally(toTransportFailure(e));
        }
        // cancel() may have run before the new hop was published
        if (hop > 0 && result.isCancelled()) {
            inFlight.get().run();
        }
    }

    /**
     * Cancels an asynchronous exchange. HttpClient may have lost the cancel handle of the exchange, so its connection
     * is also discarded, which does nothing once it is released.
     */
    private static void abort(Future<?> exchange, AsyncExecRuntime runtime) {
        exchange.cancel(true);
        if (runtime != null) {
            runtime.discardEndpoint();
        }
    }

    private Optional<Request> redirect(Request request, HttpResponse response, int hop) {
        // A request with a body is not resent
        if (request.body() != null || request.binaryBody() != null) {
            return Optional.empty();
        }
        return redirectTarget(request.method(), request.url(), response, hop).map(target -> {
            Map<String, String> headers = new LinkedHashMap<>(request.headers());
            headers.keySet().removeIf(name -> !MediaRedirects.forwards(name, request.url(), target));
            return new Request(request.method(), target, headers, null);
        });
    }

    /** Keeps caller code chained on a future off the I/O reactor threads of the asynchronous client. */
    private void dispatch(Runnable completion) {
        try {
            executor.execute(completion);
        } catch (RejectedExecutionException e) {
            // The transport is closed: the future still has to complete
            completion.run();
        }
    }

    private <T> CompletableFuture<T> onVirtualThread(HttpUriRequestBase apacheRequest, Supplier<T> call,
            Consumer<T> release) {
        CompletableFuture<T> result = cancellable(apacheRequest::cancel);
        try {
            CompletableFuture.supplyAsync(call, executor).whenComplete((value, failure) -> {
                if (failure != null) {
                    result.completeExceptionally(failure);
                } else if (!result.complete(value)) {
                    release.accept(value);
                }
            });
        } catch (RejectedExecutionException e) {
            result.completeExceptionally(toTransportFailure(e));
        }
        return result;
    }

    private static <T> CompletableFuture<T> cancellable(Runnable abort) {
        return new CompletableFuture<>() {
            @Override
            public boolean cancel(boolean mayInterruptIfRunning) {
                boolean cancelled = super.cancel(mayInterruptIfRunning);
                if (cancelled) {
                    abort.run();
                }
                return cancelled;
            }
        };
    }

    private TransportMatrixException toTransportFailure(Exception exception) {
        return new TransportMatrixException(HTTP_COMMUNICATION_FAILED,
                exception instanceof IOException ioException ? ioException : new IOException(exception));
    }

    private Response toSdkResponse(HttpResponse response, byte[] received) {
        byte[] bytes = ResponseBodies.binary(response.getCode(), received);
        Header contentTypeHeader = response.getFirstHeader("Content-Type");
        String contentType = contentTypeHeader == null ? null : contentTypeHeader.getValue();
        return new Response(response.getCode(), toHeaders(response.getHeaders()),
                ResponseBodies.text(contentType, bytes), bytes);
    }

    private SimpleHttpRequest toSimpleRequest(Request request) {
        Objects.requireNonNull(request, REQUEST);
        SimpleHttpRequest simpleRequest = new SimpleHttpRequest(toMethod(request.method()), validate(request.url()));
        request.headers().forEach(simpleRequest::addHeader);
        if (request.body() != null) {
            simpleRequest.setBody(request.body().getBytes(StandardCharsets.UTF_8), UTF_8);
        } else if (request.binaryBody() != null) {
            simpleRequest.setBody(request.binaryBody(), ContentType.APPLICATION_OCTET_STREAM);
        }
        return simpleRequest;
    }

    private HttpUriRequestBase toApacheRequest(StreamingRequest request) {
        Objects.requireNonNull(request, REQUEST);
        HttpUriRequestBase apacheRequest = new HttpUriRequestBase(toMethod(request.method()), validate(request.url()));
        request.headers().forEach(apacheRequest::addHeader);
        if (request.body() != null) {
            long length = request.contentLength();
            apacheRequest.setEntity(length == 0 ? new ByteArrayEntity(new byte[0], null)
                    : new InputStreamEntity(new CallerStream(request.body(), length), length, null));
        }
        return apacheRequest;
    }

    private URI validate(URI url) {
        URI uri = Objects.requireNonNull(url, "request URL");
        if (!uri.isAbsolute()
                || !("http".equalsIgnoreCase(uri.getScheme()) || "https".equalsIgnoreCase(uri.getScheme()))) {
            throw new IllegalArgumentException("HTTP request URL must be an absolute http or https URL");
        }
        return uri;
    }

    private HttpUriRequestBase toApacheRequest(Request request) {
        Objects.requireNonNull(request, REQUEST);
        HttpUriRequestBase apacheRequest = new HttpUriRequestBase(toMethod(request.method()), validate(request.url()));
        request.headers().forEach(apacheRequest::addHeader);
        if (request.body() != null) {
            apacheRequest.setEntity(new ByteArrayEntity(request.body().getBytes(StandardCharsets.UTF_8), UTF_8));
        } else if (request.binaryBody() != null) {
            apacheRequest.setEntity(new ByteArrayEntity(request.binaryBody(), ContentType.APPLICATION_OCTET_STREAM));
        }
        return apacheRequest;
    }

    private String toMethod(Method method) {
        Objects.requireNonNull(method, "request method");
        return switch (method) {
        case GET -> "GET";
        case POST -> "POST";
        case PUT -> "PUT";
        case PATCH -> "PATCH";
        case DELETE -> "DELETE";
        };
    }

    private Map<String, String> toHeaders(Header[] responseHeaders) {
        Map<String, String> headers = new LinkedHashMap<>();
        for (Header header : responseHeaders) {
            headers.merge(header.getName(), header.getValue(), (first, second) -> first + ", " + second);
        }
        return headers;
    }
}
