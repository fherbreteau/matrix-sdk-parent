package io.github.fherbreteau.matrix_client.http.apache5;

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

import org.apache.hc.client5.http.classic.methods.HttpUriRequestBase;
import org.apache.hc.client5.http.impl.classic.CloseableHttpClient;
import org.apache.hc.client5.http.impl.classic.HttpClients;
import org.apache.hc.core5.http.ContentType;
import org.apache.hc.core5.http.Header;
import org.apache.hc.core5.http.HttpEntity;
import org.apache.hc.core5.http.ProtocolException;
import org.apache.hc.core5.http.io.entity.ByteArrayEntity;
import org.apache.hc.core5.http.io.entity.EntityUtils;

import io.github.fherbreteau.matrix_client.core.exception.TransportMatrixException;
import io.github.fherbreteau.matrix_client.core.transport.Method;
import io.github.fherbreteau.matrix_client.core.transport.Request;
import io.github.fherbreteau.matrix_client.core.transport.Response;
import io.github.fherbreteau.matrix_client.core.transport.Transport;

/**
 * HTTP transport implementation backed by Apache HttpClient 5.
 *
 * <p>
 * The no-argument constructor creates a standard client for service-loader discovery. Applications may inject an
 * already configured or externally instrumented client through {@link #Apache5HttpTransport(CloseableHttpClient)}.
 *
 * <p>
 * This SDK transport implementation has no direct Matrix specification counterpart.
 */
public final class Apache5HttpTransport implements Transport {

    private static final String HTTP_COMMUNICATION_FAILED = "HTTP communication failed";
    private static final ContentType UTF_8 = ContentType.APPLICATION_JSON.withCharset(StandardCharsets.UTF_8);
    private final CloseableHttpClient client;

    /** Creates a transport with a standard Apache HttpClient 5 client. */
    public Apache5HttpTransport() {
        this(HttpClients.custom().disableRedirectHandling().build());
    }

    /**
     * Creates a transport using an externally configured Apache HttpClient 5 client.
     *
     * @param client configured HTTP client; it is reused unchanged
     * @throws NullPointerException if {@code client} is null
     */
    public Apache5HttpTransport(CloseableHttpClient client) {
        this.client = Objects.requireNonNull(client, "client");
    }

    @Override
    public Response execute(Request request) {
        HttpUriRequestBase apacheRequest = toApacheRequest(request);
        try (var apacheResponse = client.execute(apacheRequest)) {
            HttpEntity entity = apacheResponse.getEntity();
            byte[] bytes = entity == null ? new byte[0] : EntityUtils.toByteArray(entity, Integer.MAX_VALUE);
            Map<String, String> headers = toHeaders(apacheResponse.getHeaders());
            Header contentTypeHeader = apacheResponse.getHeader("Content-Type");
            String contentType = contentTypeHeader == null ? null : contentTypeHeader.getValue();
            String body = isTextual(contentType, bytes) ? new String(bytes, StandardCharsets.UTF_8) : null;
            return new Response(apacheResponse.getCode(), headers, body, bytes);
        } catch (IOException e) {
            throw new TransportMatrixException(HTTP_COMMUNICATION_FAILED, e);
        } catch (ProtocolException e) {
            throw new TransportMatrixException(HTTP_COMMUNICATION_FAILED, new IOException(e));
        }
    }

    @Override
    public CompletableFuture<Response> executeAsync(Request request) {
        return CompletableFuture.supplyAsync(() -> execute(request));
    }

    private HttpUriRequestBase toApacheRequest(Request request) {
        Objects.requireNonNull(request, "request");
        URI uri = Objects.requireNonNull(request.url(), "request URL");
        if (!uri.isAbsolute()
                || !("http".equalsIgnoreCase(uri.getScheme()) || "https".equalsIgnoreCase(uri.getScheme()))) {
            throw new IllegalArgumentException("HTTP request URL must be an absolute http or https URL");
        }
        HttpUriRequestBase apacheRequest = new HttpUriRequestBase(toMethod(request.method()), uri);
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
