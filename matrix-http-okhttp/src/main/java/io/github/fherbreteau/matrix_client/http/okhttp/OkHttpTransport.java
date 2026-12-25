package io.github.fherbreteau.matrix_client.http.okhttp;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.net.URI;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.BiFunction;
import java.util.function.Consumer;

import io.github.fherbreteau.matrix_client.core.exception.TransportMatrixException;
import io.github.fherbreteau.matrix_client.core.transport.Method;
import io.github.fherbreteau.matrix_client.core.transport.Request;
import io.github.fherbreteau.matrix_client.core.transport.Response;
import io.github.fherbreteau.matrix_client.core.transport.ResponseBodies;
import io.github.fherbreteau.matrix_client.core.transport.StreamingRequest;
import io.github.fherbreteau.matrix_client.core.transport.StreamingResponse;
import io.github.fherbreteau.matrix_client.core.transport.Transport;
import okhttp3.Cache;
import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.Headers;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.RequestBody;
import okhttp3.ResponseBody;
import okio.BufferedSink;

/**
 * HTTP transport implementation backed by OkHttp.
 *
 * <p>
 * The no-argument constructor creates a standard client for service-loader discovery. Applications may inject an
 * already configured or externally instrumented client through {@link #OkHttpTransport(OkHttpClient)}. An injected
 * client is owned by the transport: {@link #close()} releases its resources, including the dispatcher and connection
 * pool it may share with clients derived from it.
 *
 * <p>
 * This SDK transport implementation has no direct Matrix specification counterpart.
 */
public final class OkHttpTransport implements Transport {

    private static final String HTTP_COMMUNICATION_FAILED = "HTTP communication failed";
    private static final MediaType UTF_8 = MediaType.get("application/json; charset=utf-8");
    private final OkHttpClient client;

    /** Creates a transport with a standard OkHttp client. */
    public OkHttpTransport() {
        this(new OkHttpClient.Builder().followRedirects(false).followSslRedirects(false).build());
    }

    /**
     * Creates a transport using an externally configured OkHttp client.
     *
     * @param client configured HTTP client; it is reused unchanged and released by {@link #close()}
     * @throws NullPointerException if {@code client} is null
     */
    public OkHttpTransport(OkHttpClient client) {
        this.client = Objects.requireNonNull(client, "client");
    }

    /**
     * Shuts down the dispatcher executor, evicts the idle connections and closes the cache of the client. Pending
     * asynchronous operations are not awaited.
     *
     * @throws UncheckedIOException if the cache cannot be closed
     */
    @Override
    public void close() {
        client.dispatcher().executorService().shutdown();
        client.connectionPool().evictAll();
        Cache cache = client.cache();
        if (cache != null) {
            try {
                cache.close();
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
        }
    }

    @Override
    public Response execute(Request request) {
        okhttp3.Request okhttpRequest = toOkHttpRequest(request);
        try (okhttp3.Response response = client.newCall(okhttpRequest).execute()) {
            return toSdkResponse(response);
        } catch (IOException e) {
            throw new TransportMatrixException(HTTP_COMMUNICATION_FAILED, e);
        }
    }

    @Override
    public CompletableFuture<Response> executeAsync(Request request) {
        return enqueue(toOkHttpRequest(request), (call, response) -> {
            try (response) {
                return toSdkResponse(response);
            }
        }, response -> {
        });
    }

    @Override
    public boolean supportsStreaming() {
        return true;
    }

    @Override
    public StreamingResponse executeStreaming(StreamingRequest request) {
        Call call = client.newCall(toOkHttpRequest(request));
        try {
            return toStreamingResponse(call, call.execute());
        } catch (IOException e) {
            throw new TransportMatrixException(HTTP_COMMUNICATION_FAILED, e);
        }
    }

    @Override
    public CompletableFuture<StreamingResponse> executeStreamingAsync(StreamingRequest request) {
        return enqueue(toOkHttpRequest(request), this::toStreamingResponse, StreamingResponse::close);
    }

    private <T> CompletableFuture<T> enqueue(okhttp3.Request request, BiFunction<Call, okhttp3.Response, T> mapper,
            Consumer<T> release) {
        Call call = client.newCall(request);
        CompletableFuture<T> result = new CompletableFuture<>() {
            @Override
            public boolean cancel(boolean mayInterruptIfRunning) {
                call.cancel();
                return super.cancel(mayInterruptIfRunning);
            }
        };
        call.enqueue(new Callback() {
            @Override
            public void onFailure(Call failedCall, IOException exception) {
                result.completeExceptionally(new TransportMatrixException(HTTP_COMMUNICATION_FAILED, exception));
            }

            @Override
            public void onResponse(Call completedCall, okhttp3.Response response) {
                try {
                    T mapped = mapper.apply(completedCall, response);
                    if (!result.complete(mapped)) {
                        release.accept(mapped);
                    }
                } catch (RuntimeException exception) {
                    response.close();
                    result.completeExceptionally(exception);
                }
            }
        });
        return result;
    }

    private StreamingResponse toStreamingResponse(Call call, okhttp3.Response response) {
        return new StreamingResponse(response.code(), toSdkHeaders(response.headers()),
                new ResponseStream(response.body().byteStream(), response, call::cancel));
    }

    private okhttp3.Request toOkHttpRequest(StreamingRequest request) {
        Objects.requireNonNull(request, "request");
        String method = toMethod(request.method());
        RequestBody body = null;
        if (request.body() != null) {
            body = toStreamingBody(request.body(), request.contentLength());
        } else if (request.method() == Method.POST || request.method() == Method.PUT
                || request.method() == Method.PATCH) {
            body = RequestBody.create(new byte[0], (MediaType) null);
        }
        return builder(request.url(), request.headers()).method(method, body).build();
    }

    private RequestBody toStreamingBody(InputStream stream, long length) {
        if (length == 0) {
            return RequestBody.create(new byte[0], (MediaType) null);
        }
        AtomicBoolean consumed = new AtomicBoolean();
        return new RequestBody() {
            @Override
            public MediaType contentType() {
                // Taken from the request headers
                return null;
            }

            @Override
            public long contentLength() {
                return length;
            }

            @Override
            public boolean isOneShot() {
                return true;
            }

            @Override
            public void writeTo(BufferedSink sink) throws IOException {
                if (consumed.getAndSet(true)) {
                    throw new IOException("A streamed request body can only be sent once");
                }
                stream.transferTo(sink.outputStream());
            }
        };
    }

    private okhttp3.Request.Builder builder(URI url, Map<String, String> requestHeaders) {
        URI uri = Objects.requireNonNull(url, "request URL");
        if (!uri.isAbsolute()
                || !("http".equalsIgnoreCase(uri.getScheme()) || "https".equalsIgnoreCase(uri.getScheme()))) {
            throw new IllegalArgumentException("HTTP request URL must be an absolute http or https URL");
        }
        okhttp3.Request.Builder builder = new okhttp3.Request.Builder().url(uri.toString());
        requestHeaders.forEach(builder::header);
        return builder;
    }

    private okhttp3.Request toOkHttpRequest(Request request) {
        Objects.requireNonNull(request, "request");
        RequestBody body = toRequestBody(request);
        return builder(request.url(), request.headers()).method(toMethod(request.method()), body).build();
    }

    private RequestBody toRequestBody(Request request) {
        if (request.binaryBody() != null) {
            return RequestBody.create(request.binaryBody(), (MediaType) null);
        }
        if (request.body() != null) {
            return RequestBody.create(request.body(), UTF_8);
        }
        return null;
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

    private Response toSdkResponse(okhttp3.Response response) {
        ResponseBody responseBody = response.body();
        byte[] bytes;
        try {
            bytes = responseBody.bytes();
        } catch (IOException e) {
            throw new TransportMatrixException(HTTP_COMMUNICATION_FAILED, e);
        }
        Headers responseHeaders = response.headers();
        byte[] body = ResponseBodies.binary(response.code(), bytes);
        return new Response(response.code(), toSdkHeaders(responseHeaders),
                ResponseBodies.text(responseHeaders.get("Content-Type"), body), body);
    }

    private Map<String, String> toSdkHeaders(Headers responseHeaders) {
        Map<String, String> headers = new LinkedHashMap<>();
        for (String name : responseHeaders.names()) {
            headers.put(name, String.join(", ", responseHeaders.values(name)));
        }
        return headers;
    }

}
