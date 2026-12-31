package io.github.fherbreteau.matrix_client.core;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.Map;
import java.util.Objects;

/**
 * Successful media download or thumbnail whose content is read incrementally.
 *
 * <p>
 * The caller owns the result and must close it, whether or not the content was fully read, typically with
 * try-with-resources: an unclosed result keeps a connection busy and can block the closing of the client. Closing
 * before the end of the content abandons the transfer. Reading the content can fail with an {@link IOException}.
 *
 * <p>
 * This SDK value wraps the response of the media endpoints and has no model in the specification.
 *
 * @param headers response headers; {@code null} is treated as an empty map
 * @param content media bytes
 * @matrix.added v1.11
 * @spec https://spec.matrix.org/v1.19/client-server-api/#content-repository Content repository
 */
public record MediaDownload(Map<String, String> headers, InputStream content) implements AutoCloseable {

    /**
     * Creates a download result, copying its headers.
     *
     * @param headers response headers; {@code null} is treated as an empty map
     * @param content media bytes
     * @throws NullPointerException if {@code content} is {@code null}
     */
    public MediaDownload {
        headers = headers != null ? Map.copyOf(headers) : Map.of();
        Objects.requireNonNull(content, "content");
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
     * Returns the media type of the content.
     *
     * @return the {@code Content-Type} header, or {@code null}
     */
    public String contentType() {
        return getHeader("Content-Type");
    }

    /**
     * Returns how the content is meant to be presented, including its file name.
     *
     * @return the {@code Content-Disposition} header, or {@code null}
     */
    public String contentDisposition() {
        return getHeader("Content-Disposition");
    }

    /**
     * Closes the content, releasing the connection.
     *
     * @throws UncheckedIOException if closing the stream fails
     */
    @Override
    public void close() {
        try {
            content.close();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
