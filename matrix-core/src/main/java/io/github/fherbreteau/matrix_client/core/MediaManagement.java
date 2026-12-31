package io.github.fherbreteau.matrix_client.core;

import java.io.InputStream;
import java.net.URI;
import java.time.Duration;

import io.github.fherbreteau.matrix_client.core.exception.MatrixException;
import io.github.fherbreteau.matrix_client.core.exception.RateLimitMatrixException;
import io.github.fherbreteau.matrix_client.core.exception.UnsupportedStreamingMatrixException;
import io.github.fherbreteau.matrix_client.core.transport.Response;
import io.github.fherbreteau.matrix_client.model.media.CreateContentResponse;
import io.github.fherbreteau.matrix_client.model.media.UrlPreviewResponse;

/**
 * Performs Client-Server media repository operations, including binary uploads and downloads.
 *
 * <p>
 * Media download, upload, and reservation operations require an access token. Configuration and URL-preview requests
 * allow unauthenticated access. Homeserver and transport failures are reported as {@link MatrixException}; rate-limited
 * responses use {@link RateLimitMatrixException}.
 * <p>
 * Downloads, thumbnails, the configuration and URL previews use the authenticated endpoints added in v1.11. On a server
 * which does not support them, or which answers {@code M_UNRECOGNIZED}, the deprecated {@code /_matrix/media/v3}
 * endpoints are used instead.
 */
public interface MediaManagement {

    /**
     * Gets the configured maximum media upload size.
     *
     * @return the maximum size in bytes, or {@code null} if the homeserver does not specify one
     * @throws MatrixException if the homeserver rejects the request, including for rate limiting
     * @matrix.added v1.11
     * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv1mediaconfig GET
     *       /_matrix/client/v1/media/config
     */
    Long getConfig();

    /**
     * Downloads media from a remote or local media repository.
     *
     * @param serverName  media server name from the MXC URI
     * @param mediaId     media identifier from the MXC URI
     * @param allowRemote whether the homeserver may fetch media from a remote server, or {@code null} to omit the
     *                        parameter
     * @return the HTTP response, including headers and status; the downloaded bytes are returned by
     *         {@link Response#binaryBody()}
     * @throws NullPointerException if {@code serverName} or {@code mediaId} is {@code null}
     * @throws MatrixException      if the homeserver rejects the request, including for rate limiting
     * @matrix.added v1.11
     * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv1mediadownloadservernamemediaid GET
     *       /_matrix/client/v1/media/download/{serverName}/{mediaId}
     */
    Response download(String serverName, String mediaId, Boolean allowRemote);

    /**
     * Downloads media using a caller-supplied filename in the response disposition.
     *
     * @param serverName  media server name from the MXC URI
     * @param mediaId     media identifier from the MXC URI
     * @param fileName    suggested filename to use in the response disposition
     * @param allowRemote whether the homeserver may fetch media from a remote server, or {@code null} to omit the
     *                        parameter
     * @return the HTTP response, including headers and status; the downloaded bytes are returned by
     *         {@link Response#binaryBody()}
     * @throws NullPointerException if any path parameter is {@code null}
     * @throws MatrixException      if the homeserver rejects the request, including for rate limiting
     * @matrix.added v1.11
     * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv1mediadownloadservernamemediaidfilename
     *       GET /_matrix/client/v1/media/download/{serverName}/{mediaId}/{fileName}
     */
    Response download(String serverName, String mediaId, String fileName, Boolean allowRemote);

    /**
     * Gets a thumbnail for media from a remote or local media repository.
     *
     * @param serverName  media server name from the MXC URI
     * @param mediaId     media identifier from the MXC URI
     * @param width       requested thumbnail width in pixels; must be positive
     * @param height      requested thumbnail height in pixels; must be positive
     * @param method      thumbnail method, such as {@code crop} or {@code scale}
     * @param allowRemote whether the homeserver may fetch media from a remote server, or {@code null} to omit the
     *                        parameter
     * @param animated    whether the homeserver may return an animated thumbnail, or {@code null} to omit the
     *                        parameter. Added in Matrix v1.11.
     * @return the HTTP response, including headers and status; thumbnail bytes are returned by
     *         {@link Response#binaryBody()}
     * @throws NullPointerException     if {@code serverName}, {@code mediaId}, or {@code method} is {@code null}
     * @throws IllegalArgumentException if {@code width} or {@code height} is not positive
     * @throws MatrixException          if the homeserver rejects the request, including for rate limiting
     * @matrix.added v1.11
     * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv1mediathumbnailservernamemediaid GET
     *       /_matrix/client/v1/media/thumbnail/{serverName}/{mediaId}
     */
    Response thumbnail(String serverName, String mediaId, int width, int height, String method, Boolean allowRemote,
            Boolean animated);

    /**
     * Gets OpenGraph preview data for a URL.
     *
     * @param url       URL to preview
     * @param timestamp preferred last-modified timestamp in milliseconds, or {@code null} to omit it
     * @return preview metadata returned by the homeserver
     * @throws NullPointerException if {@code url} is {@code null}
     * @throws MatrixException      if the homeserver rejects the request, including for rate limiting
     * @matrix.added v1.11
     * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv1mediapreview_url GET
     *       /_matrix/client/v1/media/preview_url
     */
    UrlPreviewResponse previewUrl(String url, Long timestamp);

    /**
     * Reserves an MXC URI before uploading content.
     *
     * @return the reserved content URI and its optional expiration time
     * @throws MatrixException if the homeserver rejects the authenticated request or rate-limits the reservation
     * @spec https://spec.matrix.org/v1.19/client-server-api/#post_matrixmediav1create POST /_matrix/media/v1/create
     */
    CreateContentResponse createContent();

    /**
     * Uploads text as media bytes to the content repository.
     *
     * @param content     content sent as the request body
     * @param contentType media type of the content, or {@code null} to use {@code application/octet-stream}
     * @param filename    optional filename to associate with the upload, or {@code null} to omit it
     * @return MXC URI of the uploaded content
     * @throws NullPointerException if {@code content} is {@code null}
     * @throws MatrixException      if the homeserver rejects the authenticated request, including for rate limiting
     * @spec https://spec.matrix.org/v1.19/client-server-api/#post_matrixmediav3upload POST /_matrix/media/v3/upload
     */
    URI upload(String content, String contentType, String filename);

    /**
     * Uploads text as media bytes to a previously reserved MXC URI.
     *
     * @param serverName  media server name from the reserved MXC URI
     * @param mediaId     media identifier from the reserved MXC URI
     * @param content     content sent as the request body
     * @param contentType media type of the content, or {@code null} to use {@code application/octet-stream}
     * @param filename    optional filename to associate with the upload, or {@code null} to omit it
     * @throws NullPointerException if {@code serverName}, {@code mediaId}, or {@code content} is {@code null}
     * @throws MatrixException      if the homeserver rejects the authenticated request, including for rate limiting
     * @spec https://spec.matrix.org/v1.19/client-server-api/#put_matrixmediav3uploadservernamemediaid PUT
     *       /_matrix/media/v3/upload/{serverName}/{mediaId}
     */
    void upload(String serverName, String mediaId, String content, String contentType, String filename);

    /**
     * Uploads binary media bytes to the content repository without text conversion.
     *
     * @param content     raw bytes sent unchanged as the request body
     * @param contentType media type of the bytes, or {@code null} to use {@code application/octet-stream}
     * @param filename    optional filename to associate with the upload, or {@code null} to omit it
     * @return MXC URI of the uploaded content
     * @throws NullPointerException if {@code content} is {@code null}
     * @throws MatrixException      if the homeserver rejects the authenticated request, including for rate limiting
     * @spec https://spec.matrix.org/v1.19/client-server-api/#post_matrixmediav3upload POST /_matrix/media/v3/upload
     */
    URI upload(byte[] content, String contentType, String filename);

    /**
     * Uploads binary media bytes to a previously reserved MXC URI without text conversion.
     *
     * @param serverName  media server name from the reserved MXC URI
     * @param mediaId     media identifier from the reserved MXC URI
     * @param content     raw bytes sent unchanged as the request body
     * @param contentType media type of the bytes, or {@code null} to use {@code application/octet-stream}
     * @param filename    optional filename to associate with the upload, or {@code null} to omit it
     * @throws NullPointerException if {@code serverName}, {@code mediaId}, or {@code content} is {@code null}
     * @throws MatrixException      if the homeserver rejects the authenticated request, including for rate limiting
     * @spec https://spec.matrix.org/v1.19/client-server-api/#put_matrixmediav3uploadservernamemediaid PUT
     *       /_matrix/media/v3/upload/{serverName}/{mediaId}
     */
    void upload(String serverName, String mediaId, byte[] content, String contentType, String filename);

    /**
     * Downloads media without holding the content in memory. Rate-limited requests are not sent again, whatever the
     * retry policy.
     *
     * @param serverName  media server name from the MXC URI
     * @param mediaId     media identifier from the MXC URI
     * @param allowRemote whether the homeserver may fetch media from a remote server, or {@code null} to omit the
     *                        parameter
     * @param timeout     how long the server may wait for media which is not uploaded yet, sent as {@code timeout_ms},
     *                        or {@code null} to omit it. The timeouts of the transport still apply.
     * @return the content, which the caller must close
     * @throws NullPointerException                if {@code serverName} or {@code mediaId} is {@code null}
     * @throws IllegalArgumentException            if {@code timeout} is negative
     * @throws UnsupportedStreamingMatrixException if the transport does not support streaming
     * @throws UnsupportedOperationException       if this implementation does not provide streaming
     * @throws MatrixException                     if the homeserver rejects the request, including with
     *                                                 {@code M_NOT_YET_UPLOADED} when the media is still not uploaded
     * @matrix.added v1.11
     * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv1mediadownloadservernamemediaid GET
     *       /_matrix/client/v1/media/download/{serverName}/{mediaId}
     */
    default MediaDownload downloadStream(String serverName, String mediaId, Boolean allowRemote, Duration timeout) {
        throw new UnsupportedOperationException("Streaming media is not provided by this implementation");
    }

    /**
     * Downloads media with a caller-supplied filename, without holding the content in memory. Rate-limited requests are
     * not sent again, whatever the retry policy.
     *
     * @param serverName  media server name from the MXC URI
     * @param mediaId     media identifier from the MXC URI
     * @param fileName    suggested filename to use in the response disposition
     * @param allowRemote whether the homeserver may fetch media from a remote server, or {@code null} to omit the
     *                        parameter
     * @param timeout     how long the server may wait for media which is not uploaded yet, sent as {@code timeout_ms},
     *                        or {@code null} to omit it. The timeouts of the transport still apply.
     * @return the content, which the caller must close
     * @throws NullPointerException                if any path parameter is {@code null}
     * @throws IllegalArgumentException            if {@code timeout} is negative
     * @throws UnsupportedStreamingMatrixException if the transport does not support streaming
     * @throws UnsupportedOperationException       if this implementation does not provide streaming
     * @throws MatrixException                     if the homeserver rejects the request, including with
     *                                                 {@code M_NOT_YET_UPLOADED} when the media is still not uploaded
     * @matrix.added v1.11
     * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv1mediadownloadservernamemediaidfilename
     *       GET /_matrix/client/v1/media/download/{serverName}/{mediaId}/{fileName}
     */
    default MediaDownload downloadStream(String serverName, String mediaId, String fileName, Boolean allowRemote,
            Duration timeout) {
        throw new UnsupportedOperationException("Streaming media is not provided by this implementation");
    }

    /**
     * Gets a thumbnail without holding the content in memory. Rate-limited requests are not sent again, whatever the
     * retry policy.
     *
     * @param serverName  media server name from the MXC URI
     * @param mediaId     media identifier from the MXC URI
     * @param width       requested thumbnail width in pixels; must be positive
     * @param height      requested thumbnail height in pixels; must be positive
     * @param method      thumbnail method, such as {@code crop} or {@code scale}
     * @param allowRemote whether the homeserver may fetch media from a remote server, or {@code null} to omit the
     *                        parameter
     * @param animated    whether the homeserver may return an animated thumbnail, or {@code null} to omit the
     *                        parameter. Added in Matrix v1.11.
     * @param timeout     how long the server may wait for media which is not uploaded yet, sent as {@code timeout_ms},
     *                        or {@code null} to omit it. The timeouts of the transport still apply.
     * @return the content, which the caller must close
     * @throws NullPointerException                if {@code serverName}, {@code mediaId}, or {@code method} is
     *                                                 {@code null}
     * @throws IllegalArgumentException            if {@code width} or {@code height} is not positive, or
     *                                                 {@code timeout} is negative
     * @throws UnsupportedStreamingMatrixException if the transport does not support streaming
     * @throws UnsupportedOperationException       if this implementation does not provide streaming
     * @throws MatrixException                     if the homeserver rejects the request, including with
     *                                                 {@code M_NOT_YET_UPLOADED} when the media is still not uploaded
     * @matrix.added v1.11
     * @spec https://spec.matrix.org/v1.19/client-server-api/#get_matrixclientv1mediathumbnailservernamemediaid GET
     *       /_matrix/client/v1/media/thumbnail/{serverName}/{mediaId}
     */
    @SuppressWarnings("java:S107") // the parameters of thumbnail, plus the timeout
    default MediaDownload thumbnailStream(String serverName, String mediaId, int width, int height, String method,
            Boolean allowRemote, Boolean animated, Duration timeout) {
        throw new UnsupportedOperationException("Streaming media is not provided by this implementation");
    }

    /**
     * Uploads media read from a stream, without holding it in memory. The stream is read once and not closed. Such a
     * request cannot be sent again: it is not retried after rate limiting, nor after an expired access token, which is
     * refreshed for the next request.
     *
     * @param content       bytes sent unchanged as the request body; the caller closes it
     * @param contentLength number of bytes of the content, or {@code -1} when unknown; some servers, such as Synapse,
     *                          refuse an upload without its length
     * @param contentType   media type of the content, or {@code null} to use {@code application/octet-stream}
     * @param filename      optional filename to associate with the upload, or {@code null} to omit it
     * @return MXC URI of the uploaded content
     * @throws NullPointerException                if {@code content} is {@code null}
     * @throws IllegalArgumentException            if {@code contentLength} is less than {@code -1}
     * @throws UnsupportedStreamingMatrixException if the transport does not support streaming
     * @throws UnsupportedOperationException       if this implementation does not provide streaming
     * @throws MatrixException                     if the homeserver rejects the authenticated request
     * @spec https://spec.matrix.org/v1.19/client-server-api/#post_matrixmediav3upload POST /_matrix/media/v3/upload
     */
    default URI upload(InputStream content, long contentLength, String contentType, String filename) {
        throw new UnsupportedOperationException("Streaming media is not provided by this implementation");
    }

    /**
     * Uploads media read from a stream to a previously reserved MXC URI, without holding it in memory. The stream is
     * read once and not closed. Such a request cannot be sent again: it is not retried after rate limiting, nor after
     * an expired access token, which is refreshed for the next request.
     *
     * @param serverName    media server name from the reserved MXC URI
     * @param mediaId       media identifier from the reserved MXC URI
     * @param content       bytes sent unchanged as the request body; the caller closes it
     * @param contentLength number of bytes of the content, or {@code -1} when unknown; some servers, such as Synapse,
     *                          refuse an upload without its length
     * @param contentType   media type of the content, or {@code null} to use {@code application/octet-stream}
     * @param filename      optional filename to associate with the upload, or {@code null} to omit it
     * @throws NullPointerException                if {@code serverName}, {@code mediaId}, or {@code content} is
     *                                                 {@code null}
     * @throws IllegalArgumentException            if {@code contentLength} is less than {@code -1}
     * @throws UnsupportedStreamingMatrixException if the transport does not support streaming
     * @throws UnsupportedOperationException       if this implementation does not provide streaming
     * @throws MatrixException                     if the homeserver rejects the authenticated request
     * @spec https://spec.matrix.org/v1.19/client-server-api/#put_matrixmediav3uploadservernamemediaid PUT
     *       /_matrix/media/v3/upload/{serverName}/{mediaId}
     */
    default void upload(String serverName, String mediaId, InputStream content, long contentLength, String contentType,
            String filename) {
        throw new UnsupportedOperationException("Streaming media is not provided by this implementation");
    }
}
