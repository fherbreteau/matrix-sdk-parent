package io.github.fherbreteau.matrix_client.core.transport;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.Map;
import java.util.Objects;

/**
 * HTTP response whose body is consumed incrementally.
 *
 * <p>
 * The caller owns the response and must close it, whether or not the body was fully read: an unclosed response keeps a
 * connection busy and can block {@link Transport#close()}. Closing before the end of the body abandons the transfer.
 * Reading the body can fail with an {@link IOException} after the response was returned.
 *
 * <p>
 * The body is never {@code null}; it is empty when the response has no body. It is not decoded as text.
 *
 * <p>
 * This SDK transport value has no direct Matrix specification counterpart.
 *
 * @param statusCode HTTP status code
 * @param headers    response headers; {@code null} is treated as an empty map
 * @param body       response body
 */
public record StreamingResponse(int statusCode, Map<String, String> headers, InputStream body)
        implements AutoCloseable {

    /**
     * Creates a streaming response, normalizing and copying its headers.
     *
     * @param statusCode HTTP status code
     * @param headers    response headers; {@code null} is treated as an empty map
     * @param body       response body
     * @throws NullPointerException if {@code body} is {@code null}
     */
    public StreamingResponse {
        headers = headers != null ? Map.copyOf(headers) : Map.of();
        Objects.requireNonNull(body, "body");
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
     * Closes the response body.
     *
     * @throws UncheckedIOException if closing the stream fails
     */
    @Override
    public void close() {
        try {
            body.close();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
