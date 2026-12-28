package io.github.fherbreteau.matrix_client.core.internal;

import static java.lang.System.Logger.Level.INFO;
import static java.lang.System.Logger.Level.WARNING;

import java.net.URI;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.function.Consumer;

import io.github.fherbreteau.matrix_client.core.MediaManagement;
import io.github.fherbreteau.matrix_client.core.auth.MatrixAuthentication;
import io.github.fherbreteau.matrix_client.core.codec.JsonCodec;
import io.github.fherbreteau.matrix_client.core.exception.MatrixException;
import io.github.fherbreteau.matrix_client.core.internal.model.ContentUriResponse;
import io.github.fherbreteau.matrix_client.core.internal.model.MediaConfigResponse;
import io.github.fherbreteau.matrix_client.core.transport.Response;
import io.github.fherbreteau.matrix_client.core.transport.Transport;
import io.github.fherbreteau.matrix_client.model.media.CreateContentResponse;
import io.github.fherbreteau.matrix_client.model.media.UrlPreviewResponse;

public class MediaManagementImpl implements MediaManagement {

    private static final System.Logger LOGGER = System.getLogger(MediaManagementImpl.class.getName());

    private final URI baseUri;
    private final Transport transport;
    private final JsonCodec codec;
    private final MatrixAuthentication authentication;
    private final ErrorHandler handler;
    private final ServerCompatibility compatibility;

    public MediaManagementImpl(URI baseUri, Transport transport, JsonCodec codec, MatrixAuthentication authentication) {
        this(baseUri, transport, codec, authentication, ServerCompatibility.unknown());
    }

    MediaManagementImpl(URI baseUri, Transport transport, JsonCodec codec, MatrixAuthentication authentication,
            ServerCompatibility compatibility) {
        this.compatibility = Objects.requireNonNull(compatibility);
        this.baseUri = Objects.requireNonNull(baseUri);
        this.transport = Objects.requireNonNull(transport);
        this.codec = Objects.requireNonNull(codec);
        this.authentication = Objects.requireNonNull(authentication);
        handler = new ErrorHandler(codec);
    }

    @Override
    public Long getConfig() {
        Response response = getMedia("config", builder -> {
        }, false);
        return codec.deserialize(response.body(), MediaConfigResponse.class).mUploadSize();
    }

    @Override
    public Response download(String serverName, String mediaId, Boolean allowRemote) {
        return getMedia("download/{serverName}/{mediaId}", builder -> {
            if (allowRemote != null) {
                builder.queryParam("allow_remote", allowRemote);
            }
        }, true, Objects.requireNonNull(serverName), Objects.requireNonNull(mediaId));
    }

    @Override
    public Response download(String serverName, String mediaId, String fileName, Boolean allowRemote) {
        return getMedia("download/{serverName}/{mediaId}/{fileName}", builder -> {
            if (allowRemote != null) {
                builder.queryParam("allow_remote", allowRemote);
            }
        }, true, Objects.requireNonNull(serverName), Objects.requireNonNull(mediaId), Objects.requireNonNull(fileName));
    }

    @Override
    public Response thumbnail(String serverName, String mediaId, int width, int height, String method,
            Boolean allowRemote, Boolean animated) {
        if (width <= 0 || height <= 0) {
            throw new IllegalArgumentException("Thumbnail dimensions must be positive");
        }
        Objects.requireNonNull(method);
        if (animated != null) {
            compatibility.checkParameter(ServerFeature.ANIMATED_THUMBNAILS, "animated");
        }
        return getMedia("thumbnail/{serverName}/{mediaId}", builder -> {
            builder.queryParam("width", width).queryParam("height", height).queryParam("method", method);
            if (allowRemote != null) {
                builder.queryParam("allow_remote", allowRemote);
            }
            if (animated != null) {
                builder.queryParam("animated", animated);
            }
        }, true, Objects.requireNonNull(serverName), Objects.requireNonNull(mediaId));
    }

    @Override
    public UrlPreviewResponse previewUrl(String url, Long timestamp) {
        Objects.requireNonNull(url);
        Response response = getMedia("preview_url", builder -> {
            builder.queryParam("url", url);
            if (timestamp != null) {
                builder.queryParam("ts", timestamp);
            }
        }, false);
        return codec.deserialize(response.body(), UrlPreviewResponse.class);
    }

    @Override
    public CreateContentResponse createContent() {
        URI uri = UriBuilder.fromBase(baseUri).path("/_matrix/media/v1/create").build();
        Response response = transport.post(uri, authentication.buildAuthenticationHeaders(true), "{}");
        if (response.isSuccess()) {
            return codec.deserialize(response.body(), CreateContentResponse.class);
        }
        throw handler.handleException(response);
    }

    @Override
    public URI upload(String content, String contentType, String filename) {
        URI uri = uploadUri("/_matrix/media/v3/upload", filename);
        Response response = transport.post(uri, uploadHeaders(contentType), Objects.requireNonNull(content));
        if (response.isSuccess()) {
            return codec.deserialize(response.body(), ContentUriResponse.class).contentUri();
        }
        throw handler.handleException(response);
    }

    @Override
    public void upload(String serverName, String mediaId, String content, String contentType, String filename) {
        URI uri = uploadUri("/_matrix/media/v3/upload/{serverName}/{mediaId}", filename,
                Objects.requireNonNull(serverName), Objects.requireNonNull(mediaId));
        Response response = transport.put(uri, uploadHeaders(contentType), Objects.requireNonNull(content));
        if (!response.isSuccess()) {
            throw handler.handleException(response);
        }
    }

    @Override
    public URI upload(byte[] content, String contentType, String filename) {
        URI uri = uploadUri("/_matrix/media/v3/upload", filename);
        Response response = transport.postBinary(uri, uploadHeaders(contentType), Objects.requireNonNull(content));
        if (response.isSuccess()) {
            return codec.deserialize(response.body(), ContentUriResponse.class).contentUri();
        }
        throw handler.handleException(response);
    }

    @Override
    public void upload(String serverName, String mediaId, byte[] content, String contentType, String filename) {
        URI uri = uploadUri("/_matrix/media/v3/upload/{serverName}/{mediaId}", filename,
                Objects.requireNonNull(serverName), Objects.requireNonNull(mediaId));
        Response response = transport.putBinary(uri, uploadHeaders(contentType), Objects.requireNonNull(content));
        if (!response.isSuccess()) {
            throw handler.handleException(response);
        }
    }

    /**
     * Calls an authenticated media endpoint, or its deprecated {@code /_matrix/media/v3} form on a server which does
     * not support it. Both are {@code GET} requests, and the second one is only sent after {@code M_UNRECOGNIZED},
     * which proves that the first one was not processed.
     */
    private Response getMedia(String path, Consumer<UriBuilder> query, boolean required, Object... pathValues) {
        Map<String, String> headers = authentication.buildAuthenticationHeaders(required);
        if (compatibility.supports(ServerFeature.AUTHENTICATED_MEDIA)) {
            compatibility.checkEndpoint(ServerFeature.AUTHENTICATED_MEDIA);
            Response response = get("/_matrix/client/v1/media/" + path, query, headers, pathValues);
            if (response.isSuccess()) {
                return response;
            }
            MatrixException failure = handler.handleException(response);
            if (!"M_UNRECOGNIZED".equals(failure.getCode())) {
                throw failure;
            }
            LOGGER.log(WARNING,
                    "Authenticated media is not recognized by the server, retrying once with " + "/_matrix/media/v3",
                    failure);
        }
        LOGGER.log(INFO, "Using the deprecated endpoint /_matrix/media/v3/{0}", path);
        Response response = get("/_matrix/media/v3/" + path, query, headers, pathValues);
        if (response.isSuccess()) {
            return response;
        }
        throw handler.handleException(response);
    }

    private Response get(String path, Consumer<UriBuilder> query, Map<String, String> headers, Object[] pathValues) {
        UriBuilder builder = UriBuilder.fromBase(baseUri).path(path, pathValues);
        query.accept(builder);
        return transport.get(builder.build(), headers);
    }

    private URI uploadUri(String path, String filename, Object... pathValues) {
        UriBuilder builder = UriBuilder.fromBase(baseUri).path(path, pathValues);
        if (filename != null) {
            builder.queryParam("filename", filename);
        }
        return builder.build();
    }

    private Map<String, String> uploadHeaders(String contentType) {
        Map<String, String> headers = new HashMap<>(authentication.buildAuthenticationHeaders(true));
        headers.put("Content-Type", contentType == null ? "application/octet-stream" : contentType);
        return Map.copyOf(headers);
    }
}
