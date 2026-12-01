package io.github.fherbreteau.matrix_client.core.transport;

import java.net.URI;
import java.util.Map;

/**
 * Immutable description of an HTTP request passed to a transport implementation.
 *
 * <p>
 * This SDK transport value has no direct Matrix specification counterpart; the endpoint API defines the meaning of its
 * method, URI, headers, and body.
 *
 * @param method     HTTP method to use
 * @param url        absolute request URI
 * @param headers    request headers; {@code null} is treated as an empty map
 * @param body       textual request body, or {@code null} when absent
 * @param binaryBody binary request body, or {@code null} when absent; this array is defensively copied
 */
public record HttpRequest(HttpMethod method, URI url, Map<String, String> headers, String body, byte[] binaryBody) {

    /**
     * Creates a request with a textual body and no binary body.
     *
     * @param method  HTTP method to use
     * @param url     absolute request URI
     * @param headers request headers; {@code null} is treated as an empty map
     * @param body    textual request body, or {@code null} when absent
     */
    public HttpRequest(HttpMethod method, URI url, Map<String, String> headers, String body) {
        this(method, url, headers, body, null);
    }

    /**
     * Creates a request, normalizing headers and defensively copying its binary body.
     *
     * @param method     HTTP method to use
     * @param url        absolute request URI
     * @param headers    request headers; {@code null} is treated as an empty map
     * @param body       textual request body, or {@code null} when absent
     * @param binaryBody binary request body, or {@code null} when absent
     * @throws IllegalArgumentException if both textual and binary bodies are provided
     * @throws NullPointerException     if {@code headers} contains a null key or value
     */
    public HttpRequest {
        headers = headers != null ? Map.copyOf(headers) : Map.of();
        binaryBody = binaryBody == null ? null : binaryBody.clone();
        if (body != null && binaryBody != null) {
            throw new IllegalArgumentException("Only one request body representation may be set");
        }
    }

    /**
     * Returns a defensive copy of the binary request body.
     *
     * @return a copy of the binary body, or {@code null} if no binary body is present
     */
    @Override
    public byte[] binaryBody() {
        return binaryBody == null ? null : binaryBody.clone();
    }
}