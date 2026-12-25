package io.github.fherbreteau.matrix_client.http.jdk;

import io.github.fherbreteau.matrix_client.core.transport.MediaRedirects;
import java.io.FilterInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpRequest.BodyPublishers;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.ExecutionException;

import io.github.fherbreteau.matrix_client.core.exception.TransportMatrixException;
import io.github.fherbreteau.matrix_client.core.transport.Method;
import io.github.fherbreteau.matrix_client.core.transport.Request;
import io.github.fherbreteau.matrix_client.core.transport.Response;
import io.github.fherbreteau.matrix_client.core.transport.ResponseBodies;
import io.github.fherbreteau.matrix_client.core.transport.StreamingRequest;
import io.github.fherbreteau.matrix_client.core.transport.StreamingResponse;
import io.github.fherbreteau.matrix_client.core.transport.Transport;
import java.net.http.HttpHeaders;

/**
 * HTTP transport implementation backed by the JDK {@link HttpClient}.
 *
 * <p>
 * The no-argument constructor creates a standard JDK client for service-loader discovery. Applications may inject an
 * already configured or externally instrumented client through {@link #JdkHttpTransport(HttpClient)}.
 *
 * <p>
 * Redirects are followed for media downloads and thumbnails only: {@code GET} requests answered with 301, 302, 303, 307
 * or 308, at most five times, never from {@code https} to {@code http}. {@code Authorization}, {@code Cookie} and
 * {@code Proxy-Authorization} are dropped as soon as the scheme, host or port changes. Any other 3xx response is
 * returned to the caller. An injected client configured to follow redirects itself applies its own rules instead.
 *
 * <p>
 * This SDK transport implementation has no direct Matrix specification counterpart.
 */
public final class JdkHttpTransport implements Transport {

    private static final String HTTP_COMMUNICATION_FAILED = "HTTP communication failed";
    private final HttpClient client;

    /**
     * Creates a transport with a standard JDK HTTP client.
     */
    public JdkHttpTransport() {
        this(HttpClient.newBuilder().followRedirects(HttpClient.Redirect.NEVER).build());
    }

    /**
     * Creates a transport using an externally configured JDK HTTP client.
     *
     * @param client configured HTTP client; it is reused unchanged and owned by the transport: {@link #close()} closes
     *                   it
     * @throws NullPointerException if {@code client} is null
     */
    public JdkHttpTransport(HttpClient client) {
        this.client = Objects.requireNonNull(client, "client");
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void close() {
        client.close();
    }

    @Override
    public Response execute(Request request) {
        return toSdkResponse(send(toJdkRequest(request), HttpResponse.BodyHandlers.ofByteArray()));
    }

    @Override
    public CompletableFuture<Response> executeAsync(Request request) {
        return sendAsync(toJdkRequest(request), HttpResponse.BodyHandlers.ofByteArray(), this::toSdkResponse,
                response -> {
                });
    }

    @Override
    public boolean supportsStreaming() {
        return true;
    }

    @Override
    public StreamingResponse executeStreaming(StreamingRequest request) {
        return toStreamingResponse(send(toJdkRequest(request), HttpResponse.BodyHandlers.ofInputStream()));
    }

    @Override
    public CompletableFuture<StreamingResponse> executeStreamingAsync(StreamingRequest request) {
        return sendAsync(toJdkRequest(request), HttpResponse.BodyHandlers.ofInputStream(), this::toStreamingResponse,
                StreamingResponse::close);
    }

    private <T> HttpResponse<T> send(HttpRequest request, HttpResponse.BodyHandler<T> handler) {
        try {
            HttpRequest current = request;
            for (int hop = 0;; hop++) {
                HttpResponse<T> response = client.send(current, handler);
                Optional<HttpRequest> redirect = redirect(response, hop);
                if (redirect.isEmpty()) {
                    return response;
                }
                discard(response);
                current = redirect.get();
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new TransportMatrixException("HTTP request was interrupted", new IOException("Interrupted", e));
        } catch (IOException e) {
            throw new TransportMatrixException(HTTP_COMMUNICATION_FAILED, e);
        }
    }

    private <T, R> CompletableFuture<R> sendAsync(HttpRequest request, HttpResponse.BodyHandler<T> handler,
            Function<HttpResponse<T>, R> mapper, Consumer<R> release) {
        AtomicReference<CompletableFuture<?>> inFlight = new AtomicReference<>();
        CompletableFuture<R> result = new CompletableFuture<>() {
            @Override
            public boolean cancel(boolean mayInterruptIfRunning) {
                boolean cancelled = super.cancel(mayInterruptIfRunning);
                if (cancelled) {
                    inFlight.get().cancel(true);
                }
                return cancelled;
            }
        };
        sendHop(request, handler, 0, inFlight, result, mapper, release);
        return result;
    }

    private <T, R> void sendHop(HttpRequest request, HttpResponse.BodyHandler<T> handler, int hop,
            AtomicReference<CompletableFuture<?>> inFlight, CompletableFuture<R> result,
            Function<HttpResponse<T>, R> mapper, Consumer<R> release) {
        CompletableFuture<HttpResponse<T>> sent = client.sendAsync(request, handler);
        inFlight.set(sent);
        // cancel() may have run before the new hop was published
        if (result.isCancelled()) {
            sent.cancel(true);
        }
        sent.whenComplete((response, failure) -> {
            if (failure != null) {
                result.completeExceptionally(toTransportFailure(failure));
                return;
            }
            try {
                Optional<HttpRequest> redirect = redirect(response, hop);
                if (redirect.isPresent()) {
                    discard(response);
                    sendHop(redirect.get(), handler, hop + 1, inFlight, result, mapper, release);
                    return;
                }
                R mapped = mapper.apply(response);
                if (!result.complete(mapped)) {
                    release.accept(mapped);
                }
            } catch (RuntimeException e) {
                result.completeExceptionally(toTransportFailure(e));
            }
        });
    }

    private Optional<HttpRequest> redirect(HttpResponse<?> response, int hop) {
        HttpRequest request = response.request();
        // A request with a body is not resent
        if (request.bodyPublisher().map(HttpRequest.BodyPublisher::contentLength).orElse(0L) != 0) {
            return Optional.empty();
        }
        return MediaRedirects
                .target(Method.valueOf(request.method()), request.uri(), response.statusCode(),
                        response.headers().firstValue("Location").orElse(null), hop)
                .map(target -> HttpRequest
                        .newBuilder(request, (name, value) -> MediaRedirects.forwards(name, request.uri(), target))
                        .uri(target).build());
    }

    private void discard(HttpResponse<?> response) {
        if (response.body() instanceof InputStream stream) {
            try {
                stream.close();
            } catch (IOException e) {
                throw new TransportMatrixException(HTTP_COMMUNICATION_FAILED, e);
            }
        }
    }

    private HttpRequest toJdkRequest(Request request) {
        Objects.requireNonNull(request, "request");
        return builder(request.url(), request.headers()).method(toJdkMethod(request.method()), toBodyPublisher(request))
                .build();
    }

    private HttpRequest toJdkRequest(StreamingRequest request) {
        Objects.requireNonNull(request, "request");
        return builder(request.url(), request.headers()).method(toJdkMethod(request.method()), toBodyPublisher(request))
                .build();
    }

    private HttpRequest.Builder builder(URI url, Map<String, String> headers) {
        Objects.requireNonNull(url, "request URL");
        if (!url.isAbsolute()) {
            throw new IllegalArgumentException("HTTP request URL must be absolute");
        }
        if (!"http".equalsIgnoreCase(url.getScheme()) && !"https".equalsIgnoreCase(url.getScheme())) {
            throw new IllegalArgumentException("HTTP request URL must use http or https");
        }
        HttpRequest.Builder builder = HttpRequest.newBuilder(url);
        headers.forEach(builder::header);
        return builder;
    }

    private String toJdkMethod(Method method) {
        Objects.requireNonNull(method, "request method");
        return switch (method) {
        case GET -> "GET";
        case POST -> "POST";
        case PUT -> "PUT";
        case PATCH -> "PATCH";
        case DELETE -> "DELETE";
        };
    }

    private HttpRequest.BodyPublisher toBodyPublisher(Request request) {
        if (request.body() != null && request.binaryBody() != null) {
            throw new IllegalArgumentException("Only one request body representation may be set");
        }
        if (request.binaryBody() != null) {
            return BodyPublishers.ofByteArray(request.binaryBody());
        }
        if (request.body() != null) {
            return BodyPublishers.ofString(request.body(), StandardCharsets.UTF_8);
        }
        return BodyPublishers.noBody();
    }

    private HttpRequest.BodyPublisher toBodyPublisher(StreamingRequest request) {
        if (request.body() == null) {
            return BodyPublishers.noBody();
        }
        // The JDK closes the streams it reads, but this one belongs to the caller.
        InputStream unclosable = new FilterInputStream(request.body()) {
            @Override
            public void close() {
                // Closed by the caller
            }
        };
        AtomicBoolean consumed = new AtomicBoolean();
        HttpRequest.BodyPublisher publisher = BodyPublishers.ofInputStream(() -> {
            if (consumed.getAndSet(true)) {
                throw new IllegalStateException("A streamed request body can only be sent once");
            }
            return unclosable;
        });
        if (request.contentLength() < 0) {
            return publisher;
        }
        return request.contentLength() == 0 ? BodyPublishers.noBody()
                : BodyPublishers.fromPublisher(publisher, request.contentLength());
    }

    private Response toSdkResponse(HttpResponse<byte[]> response) {
        byte[] bytes = ResponseBodies.binary(response.statusCode(), response.body());
        String contentType = response.headers().firstValue("Content-Type").orElse(null);
        return new Response(response.statusCode(), toSdkHeaders(response.headers()),
                ResponseBodies.text(contentType, bytes), bytes);
    }

    private StreamingResponse toStreamingResponse(HttpResponse<InputStream> response) {
        return new StreamingResponse(response.statusCode(), toSdkHeaders(response.headers()), response.body());
    }

    private Map<String, String> toSdkHeaders(HttpHeaders headers) {
        Map<String, String> result = new LinkedHashMap<>();
        headers.map().forEach((name, values) -> result.put(name, values == null ? null : String.join(", ", values)));
        return result;
    }

    private TransportMatrixException toTransportFailure(Throwable throwable) {
        Throwable cause = throwable;
        while (cause instanceof CompletionException || cause instanceof ExecutionException) {
            if (cause.getCause() == null) {
                break;
            }
            cause = cause.getCause();
        }
        if (cause instanceof TransportMatrixException transportException) {
            return transportException;
        }
        if (cause instanceof IOException ioException) {
            return new TransportMatrixException(HTTP_COMMUNICATION_FAILED, ioException);
        }
        return new TransportMatrixException(HTTP_COMMUNICATION_FAILED,
                new IOException(cause == null ? HTTP_COMMUNICATION_FAILED : cause.getMessage(), cause));
    }
}
