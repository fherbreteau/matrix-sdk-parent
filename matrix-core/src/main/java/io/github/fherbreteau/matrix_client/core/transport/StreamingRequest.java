package io.github.fherbreteau.matrix_client.core.transport;

import java.io.InputStream;
import java.net.URI;
import java.util.Map;
import java.util.Objects;

/**
 * Description of an HTTP request whose body, if any, is read incrementally from a stream.
 *
 * <p>
 * The stream is owned by the caller: a transport reads it once and never closes it. The caller closes it after the
 * exchange has completed, failed or been cancelled. A request with a body cannot be sent twice.
 *
 * <p>
 * This SDK transport value has no direct Matrix specification counterpart.
 *
 * @param method        HTTP method to use
 * @param url           absolute request URI
 * @param headers       request headers; {@code null} is treated as an empty map
 * @param body          request body, or {@code null} when absent
 * @param contentLength number of bytes of the body, or {@code -1} when unknown; ignored without a body
 */
public record StreamingRequest(Method method, URI url, Map<String, String> headers, InputStream body,
        long contentLength) {

    /**
     * Creates a streaming request, normalizing and copying its headers.
     *
     * @param method        HTTP method to use
     * @param url           absolute request URI
     * @param headers       request headers; {@code null} is treated as an empty map
     * @param body          request body, or {@code null} when absent
     * @param contentLength number of bytes of the body, or {@code -1} when unknown
     * @throws NullPointerException     if {@code method} or {@code url} is {@code null}
     * @throws IllegalArgumentException if {@code contentLength} is less than {@code -1}
     */
    public StreamingRequest {
        Objects.requireNonNull(method, "method");
        Objects.requireNonNull(url, "url");
        headers = headers != null ? Map.copyOf(headers) : Map.of();
        if (contentLength < -1) {
            throw new IllegalArgumentException("Content length must be -1 or positive");
        }
    }
}
