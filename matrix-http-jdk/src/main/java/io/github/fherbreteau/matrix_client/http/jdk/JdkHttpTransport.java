package io.github.fherbreteau.matrix_client.http.jdk;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpRequest.BodyPublishers;
import java.net.http.HttpResponse;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.nio.charset.CharsetDecoder;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.ExecutionException;

import io.github.fherbreteau.matrix_client.core.exception.TransportMatrixException;
import io.github.fherbreteau.matrix_client.core.transport.Method;
import io.github.fherbreteau.matrix_client.core.transport.Request;
import io.github.fherbreteau.matrix_client.core.transport.Response;
import io.github.fherbreteau.matrix_client.core.transport.Transport;
import java.net.http.HttpHeaders;
import java.nio.ByteBuffer;
import java.util.Locale;

/**
 * HTTP transport implementation backed by the JDK {@link HttpClient}.
 *
 * <p>
 * The no-argument constructor creates a standard JDK client for service-loader discovery. Applications may inject an
 * already configured or externally instrumented client through {@link #JdkHttpTransport(HttpClient)}.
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
     * @param client configured HTTP client; it is reused unchanged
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
        HttpRequest jdkRequest = toJdkRequest(request);
        try {
            HttpResponse<byte[]> response = client.send(jdkRequest, HttpResponse.BodyHandlers.ofByteArray());
            return toSdkResponse(response);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new TransportMatrixException("HTTP request was interrupted", new IOException("Interrupted", e));
        } catch (IOException e) {
            throw new TransportMatrixException(HTTP_COMMUNICATION_FAILED, e);
        }
    }

    @Override
    public CompletableFuture<Response> executeAsync(Request request) {
        HttpRequest jdkRequest = toJdkRequest(request);
        CompletableFuture<HttpResponse<byte[]>> sent = client.sendAsync(jdkRequest,
                HttpResponse.BodyHandlers.ofByteArray());
        return sent.thenApply(this::toSdkResponse).exceptionally(throwable -> {
            throw toTransportFailure(throwable);
        });
    }

    private HttpRequest toJdkRequest(Request request) {
        Objects.requireNonNull(request, "request");
        URI url = Objects.requireNonNull(request.url(), "request URL");
        if (!url.isAbsolute()) {
            throw new IllegalArgumentException("HTTP request URL must be absolute");
        }
        if (!"http".equalsIgnoreCase(url.getScheme()) && !"https".equalsIgnoreCase(url.getScheme())) {
            throw new IllegalArgumentException("HTTP request URL must use http or https");
        }

        HttpRequest.Builder builder = HttpRequest.newBuilder(url);
        request.headers().forEach(builder::header);
        builder.method(toJdkMethod(request.method()), toBodyPublisher(request));
        return builder.build();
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

    private Response toSdkResponse(HttpResponse<byte[]> response) {
        byte[] bytes = response.body() == null ? new byte[0] : response.body();
        Map<String, String> headers = toSdkHeaders(response.headers());
        String contentType = response.headers().firstValue("Content-Type").orElse(null);
        String body = isTextual(contentType, bytes) ? decodeUtf8(bytes) : null;
        return new Response(response.statusCode(), headers, body, bytes);
    }

    private Map<String, String> toSdkHeaders(HttpHeaders headers) {
        Map<String, String> result = new LinkedHashMap<>();
        headers.map().forEach((name, values) -> result.put(name, values == null ? null : String.join(", ", values)));
        return result;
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
        return isUtf8(bytes);
    }

    private boolean isUtf8(byte[] bytes) {
        CharsetDecoder decoder = StandardCharsets.UTF_8.newDecoder().onMalformedInput(CodingErrorAction.REPORT)
                .onUnmappableCharacter(CodingErrorAction.REPORT);
        try {
            decoder.decode(ByteBuffer.wrap(bytes));
            return true;
        } catch (CharacterCodingException e) {
            return false;
        }
    }

    private String decodeUtf8(byte[] bytes) {
        return new String(bytes, StandardCharsets.UTF_8);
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
