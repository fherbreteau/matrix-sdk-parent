package io.github.fherbreteau.matrix_client.core.internal;

import java.net.URI;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

import io.github.fherbreteau.matrix_client.core.MediaManagement;
import io.github.fherbreteau.matrix_client.core.auth.MatrixAuthentication;
import io.github.fherbreteau.matrix_client.core.codec.JsonCodec;
import io.github.fherbreteau.matrix_client.core.internal.model.ContentUriResponse;
import io.github.fherbreteau.matrix_client.core.internal.model.MediaConfigResponse;
import io.github.fherbreteau.matrix_client.core.transport.HttpResponse;
import io.github.fherbreteau.matrix_client.core.transport.HttpTransport;
import io.github.fherbreteau.matrix_client.model.media.CreateContentResponse;
import io.github.fherbreteau.matrix_client.model.media.UrlPreviewResponse;

public class MediaManagementImpl implements MediaManagement {

    private final URI baseUri;
    private final HttpTransport transport;
    private final JsonCodec codec;
    private final MatrixAuthentication authentication;
    private final ErrorHandler handler;

    public MediaManagementImpl(URI baseUri, HttpTransport transport, JsonCodec codec,
            MatrixAuthentication authentication) {
        this.baseUri = Objects.requireNonNull(baseUri);
        this.transport = Objects.requireNonNull(transport);
        this.codec = Objects.requireNonNull(codec);
        this.authentication = Objects.requireNonNull(authentication);
        handler = new ErrorHandler(codec);
    }

    @Override
    public Long getConfig() {
        URI uri = UriBuilder.fromBase(baseUri).path("/_matrix/client/v1/media/config").build();
        HttpResponse response = transport.get(uri, authentication.buildAuthenticationHeaders(false));
        if (response.isSuccess()) {
            return codec.deserialize(response.body(), MediaConfigResponse.class).mUploadSize();
        }
        throw handler.handleException(response);
    }

    @Override
    public HttpResponse download(String serverName, String mediaId, Boolean allowRemote) {
        UriBuilder builder = UriBuilder.fromBase(baseUri).path(
                "/_matrix/client/v1/media/download/{serverName}/{mediaId}", Objects.requireNonNull(serverName),
                Objects.requireNonNull(mediaId));
        if (allowRemote != null) {
            builder.queryParam("allow_remote", allowRemote);
        }
        return getResponse(builder.build());
    }

    @Override
    public HttpResponse download(String serverName, String mediaId, String fileName, Boolean allowRemote) {
        UriBuilder builder = UriBuilder.fromBase(baseUri).path(
                "/_matrix/client/v1/media/download/{serverName}/{mediaId}/{fileName}",
                Objects.requireNonNull(serverName), Objects.requireNonNull(mediaId), Objects.requireNonNull(fileName));
        if (allowRemote != null) {
            builder.queryParam("allow_remote", allowRemote);
        }
        return getResponse(builder.build());
    }

    @Override
    public HttpResponse thumbnail(String serverName, String mediaId, int width, int height, String method,
            Boolean allowRemote, Boolean animated) {
        if (width <= 0 || height <= 0) {
            throw new IllegalArgumentException("Thumbnail dimensions must be positive");
        }
        UriBuilder builder = UriBuilder.fromBase(baseUri)
                .path("/_matrix/client/v1/media/thumbnail/{serverName}/{mediaId}", Objects.requireNonNull(serverName),
                        Objects.requireNonNull(mediaId))
                .queryParam("width", width).queryParam("height", height)
                .queryParam("method", Objects.requireNonNull(method));
        if (allowRemote != null) {
            builder.queryParam("allow_remote", allowRemote);
        }
        if (animated != null) {
            builder.queryParam("animated", animated);
        }
        return getResponse(builder.build());
    }

    @Override
    public UrlPreviewResponse previewUrl(String url, Long timestamp) {
        UriBuilder builder = UriBuilder.fromBase(baseUri).path("/_matrix/client/v1/media/preview_url").queryParam("url",
                Objects.requireNonNull(url));
        if (timestamp != null) {
            builder.queryParam("ts", timestamp);
        }
        HttpResponse response = transport.get(builder.build(), authentication.buildAuthenticationHeaders(false));
        if (response.isSuccess()) {
            return codec.deserialize(response.body(), UrlPreviewResponse.class);
        }
        throw handler.handleException(response);
    }

    @Override
    public CreateContentResponse createContent() {
        URI uri = UriBuilder.fromBase(baseUri).path("/_matrix/media/v1/create").build();
        HttpResponse response = transport.post(uri, authentication.buildAuthenticationHeaders(true), "{}");
        if (response.isSuccess()) {
            return codec.deserialize(response.body(), CreateContentResponse.class);
        }
        throw handler.handleException(response);
    }

    @Override
    public URI upload(String content, String contentType, String filename) {
        URI uri = uploadUri("/_matrix/media/v3/upload", filename);
        HttpResponse response = transport.post(uri, uploadHeaders(contentType), Objects.requireNonNull(content));
        if (response.isSuccess()) {
            return codec.deserialize(response.body(), ContentUriResponse.class).contentUri();
        }
        throw handler.handleException(response);
    }

    @Override
    public void upload(String serverName, String mediaId, String content, String contentType, String filename) {
        URI uri = uploadUri("/_matrix/media/v3/upload/{serverName}/{mediaId}", filename,
                Objects.requireNonNull(serverName), Objects.requireNonNull(mediaId));
        HttpResponse response = transport.put(uri, uploadHeaders(contentType), Objects.requireNonNull(content));
        if (!response.isSuccess()) {
            throw handler.handleException(response);
        }
    }

    @Override
    public URI upload(byte[] content, String contentType, String filename) {
        URI uri = uploadUri("/_matrix/media/v3/upload", filename);
        HttpResponse response = transport.postBinary(uri, uploadHeaders(contentType), Objects.requireNonNull(content));
        if (response.isSuccess()) {
            return codec.deserialize(response.body(), ContentUriResponse.class).contentUri();
        }
        throw handler.handleException(response);
    }

    @Override
    public void upload(String serverName, String mediaId, byte[] content, String contentType, String filename) {
        URI uri = uploadUri("/_matrix/media/v3/upload/{serverName}/{mediaId}", filename,
                Objects.requireNonNull(serverName), Objects.requireNonNull(mediaId));
        HttpResponse response = transport.putBinary(uri, uploadHeaders(contentType), Objects.requireNonNull(content));
        if (!response.isSuccess()) {
            throw handler.handleException(response);
        }
    }

    private HttpResponse getResponse(URI uri) {
        HttpResponse response = transport.get(uri, authentication.buildAuthenticationHeaders(true));
        if (!response.isSuccess()) {
            throw handler.handleException(response);
        }
        return response;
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
