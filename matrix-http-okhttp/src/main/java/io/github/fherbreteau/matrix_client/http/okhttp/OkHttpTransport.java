package io.github.fherbreteau.matrix_client.http.okhttp;

import java.io.IOException;
import java.net.URI;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.CharsetDecoder;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;

import io.github.fherbreteau.matrix_client.core.exception.TransportMatrixException;
import io.github.fherbreteau.matrix_client.core.transport.Method;
import io.github.fherbreteau.matrix_client.core.transport.Request;
import io.github.fherbreteau.matrix_client.core.transport.Response;
import io.github.fherbreteau.matrix_client.core.transport.Transport;
import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.Headers;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.RequestBody;
import okhttp3.ResponseBody;

/**
 * HTTP transport implementation backed by OkHttp.
 *
 * <p>
 * The no-argument constructor creates a standard client for service-loader discovery. Applications may inject an
 * already configured or externally instrumented client through {@link #OkHttpTransport(OkHttpClient)}.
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
     * @param client configured HTTP client; it is reused unchanged
     * @throws NullPointerException if {@code client} is null
     */
    public OkHttpTransport(OkHttpClient client) {
        this.client = Objects.requireNonNull(client, "client");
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
        okhttp3.Request okhttpRequest = toOkHttpRequest(request);
        Call call = client.newCall(okhttpRequest);
        CompletableFuture<Response> result = new CompletableFuture<>() {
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
                try (response) {
                    result.complete(toSdkResponse(response));
                } catch (RuntimeException exception) {
                    result.completeExceptionally(exception);
                }
            }
        });
        return result;
    }

    private okhttp3.Request toOkHttpRequest(Request request) {
        Objects.requireNonNull(request, "request");
        URI uri = Objects.requireNonNull(request.url(), "request URL");
        if (!uri.isAbsolute()
                || !("http".equalsIgnoreCase(uri.getScheme()) || "https".equalsIgnoreCase(uri.getScheme()))) {
            throw new IllegalArgumentException("HTTP request URL must be an absolute http or https URL");
        }
        RequestBody body = toRequestBody(request);
        okhttp3.Request.Builder builder = new okhttp3.Request.Builder().url(uri.toString());
        request.headers().forEach(builder::header);
        builder.method(toMethod(request.method()), body);
        return builder.build();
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
            bytes = responseBody == null ? new byte[0] : responseBody.bytes();
        } catch (IOException e) {
            throw new TransportMatrixException(HTTP_COMMUNICATION_FAILED, e);
        }
        Headers responseHeaders = response.headers();
        Map<String, String> headers = new LinkedHashMap<>();
        for (String name : responseHeaders.names()) {
            headers.put(name, String.join(", ", responseHeaders.values(name)));
        }
        String contentType = responseHeaders.get("Content-Type");
        String body = isTextual(contentType, bytes) ? new String(bytes, StandardCharsets.UTF_8) : null;
        return new Response(response.code(), headers, body, bytes);
    }

    private boolean isTextual(String contentType, byte[] bytes) {
        if (bytes.length == 0) {
            return false;
        }
        if (contentType != null) {
            String type = contentType.toLowerCase(Locale.ROOT).split(";", 2)[0].trim();
            return type.startsWith("text/") || type.equals("application/json") || type.endsWith("+json")
                    || type.equals("application/xml") || type.endsWith("+xml") || type.equals("application/javascript")
                    || type.equals("application/x-www-form-urlencoded");
        }
        CharsetDecoder decoder = StandardCharsets.UTF_8.newDecoder().onMalformedInput(CodingErrorAction.REPORT)
                .onUnmappableCharacter(CodingErrorAction.REPORT);
        try {
            decoder.decode(ByteBuffer.wrap(bytes));
            return true;
        } catch (CharacterCodingException e) {
            return false;
        }
    }

}
