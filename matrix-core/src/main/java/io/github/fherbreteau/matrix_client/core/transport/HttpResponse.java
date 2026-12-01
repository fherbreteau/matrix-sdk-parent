package io.github.fherbreteau.matrix_client.core.transport;

import java.util.Map;

/**
 * Immutable representation of an HTTP response returned by a transport implementation.
 *
 * <p>
 * This SDK transport value has no direct Matrix specification counterpart; Matrix endpoint responses are represented by
 * feature-specific models.
 *
 * @param statusCode HTTP status code
 * @param headers    response headers; {@code null} is treated as an empty map
 * @param body       textual response body, or {@code null} when absent
 * @param binaryBody binary response body, or {@code null} when absent; this array is defensively copied
 */
public record HttpResponse(int statusCode, Map<String, String> headers, String body, byte[] binaryBody) {

    /**
     * Creates a response with a textual body and no binary body.
     *
     * @param statusCode HTTP status code
     * @param headers    response headers; {@code null} is treated as an empty map
     * @param body       textual response body, or {@code null} when absent
     */
    public HttpResponse(int statusCode, Map<String, String> headers, String body) {
        this(statusCode, headers, body, null);
    }

    /**
     * Creates a response, normalizing headers and defensively copying its binary body.
     *
     * @param statusCode HTTP status code
     * @param headers    response headers; {@code null} is treated as an empty map
     * @param body       textual response body, or {@code null} when absent
     * @param binaryBody binary response body, or {@code null} when absent
     * @throws NullPointerException if {@code headers} contains a null key or value
     */
    public HttpResponse {
        headers = headers != null ? Map.copyOf(headers) : Map.of();
        binaryBody = binaryBody == null ? null : binaryBody.clone();
    }

    /**
     * Returns a defensive copy of the binary response body.
     *
     * @return a copy of the binary body, or {@code null} if no binary body is present
     */
    @Override
    public byte[] binaryBody() {
        return binaryBody == null ? null : binaryBody.clone();
    }

    /**
     * Finds a response header without regard to the case of its name.
     *
     * @param name header name to find; {@code null} returns {@code null}
     * @return matching header value, or {@code null} if no such header exists
     */
    public String getHeader(String name) {
        if (name == null) {
            return null;
        }
        return headers.entrySet().stream().filter(entry -> entry.getKey().equalsIgnoreCase(name))
                .map(Map.Entry::getValue).findFirst().orElse(null);
    }

    /**
     * Indicates whether the status code represents a successful 2xx response.
     *
     * @return {@code true} for status codes from 200 through 299; otherwise {@code false}
     */
    public boolean isSuccess() {
        return statusCode >= 200 && statusCode < 300;
    }

    /**
     * Indicates whether the response has HTTP status 404.
     *
     * @return {@code true} if the status code is 404; otherwise {@code false}
     */
    public boolean isNotFound() {
        return statusCode == 404;
    }
}