package io.github.fherbreteau.matrix_client.core.internal;

import io.github.fherbreteau.matrix_client.core.MediaDownload;
import io.github.fherbreteau.matrix_client.core.async.AsyncMediaManagement;
import io.github.fherbreteau.matrix_client.core.transport.Response;
import io.github.fherbreteau.matrix_client.core.transport.Transport;
import io.github.fherbreteau.matrix_client.model.media.CreateContentResponse;
import io.github.fherbreteau.matrix_client.model.media.UrlPreviewResponse;
import java.io.InputStream;
import java.net.URI;
import java.time.Duration;
import java.util.concurrent.CompletableFuture;

/** Sends the requests of {@link MediaManagementImpl} without blocking. Thread-safe. */
final class AsyncMediaManagementImpl implements AsyncMediaManagement {

    private final MediaManagementImpl delegate;
    private final Transport transport;

    AsyncMediaManagementImpl(MediaManagementImpl delegate, Transport transport) {
        this.delegate = delegate;
        this.transport = transport;
    }

    @Override
    public CompletableFuture<Long> getConfig() {
        return delegate.getConfigAsync();
    }

    @Override
    public CompletableFuture<Response> download(String serverName, String mediaId, Boolean allowRemote) {
        return delegate.downloadAsync(serverName, mediaId, allowRemote);
    }

    @Override
    public CompletableFuture<Response> download(String serverName, String mediaId, String fileName,
            Boolean allowRemote) {
        return delegate.downloadAsync(serverName, mediaId, fileName, allowRemote);
    }

    @Override
    public CompletableFuture<Response> thumbnail(String serverName, String mediaId, int width, int height,
            String method, Boolean allowRemote, Boolean animated) {
        return delegate.thumbnailAsync(serverName, mediaId, width, height, method, allowRemote, animated);
    }

    @Override
    public CompletableFuture<UrlPreviewResponse> previewUrl(String url, Long timestamp) {
        return delegate.previewUrlAsync(url, timestamp);
    }

    @Override
    public CompletableFuture<CreateContentResponse> createContent() {
        return ApiCall.async(transport, delegate::createContentCall);
    }

    @Override
    public CompletableFuture<URI> upload(String content, String contentType, String filename) {
        return ApiCall.async(transport, () -> delegate.uploadCall(content, contentType, filename));
    }

    @Override
    public CompletableFuture<Void> upload(String serverName, String mediaId, String content, String contentType,
            String filename) {
        return ApiCall.async(transport, () -> delegate.uploadCall(serverName, mediaId, content, contentType, filename));
    }

    @Override
    public CompletableFuture<URI> upload(byte[] content, String contentType, String filename) {
        return ApiCall.async(transport, () -> delegate.uploadCall(content, contentType, filename));
    }

    @Override
    public CompletableFuture<Void> upload(String serverName, String mediaId, byte[] content, String contentType,
            String filename) {
        return ApiCall.async(transport, () -> delegate.uploadCall(serverName, mediaId, content, contentType, filename));
    }

    @Override
    public CompletableFuture<MediaDownload> downloadStream(String serverName, String mediaId, Boolean allowRemote,
            Duration timeout) {
        return delegate.downloadStreamAsync(serverName, mediaId, allowRemote, timeout);
    }

    @Override
    public CompletableFuture<MediaDownload> downloadStream(String serverName, String mediaId, String fileName,
            Boolean allowRemote, Duration timeout) {
        return delegate.downloadStreamAsync(serverName, mediaId, fileName, allowRemote, timeout);
    }

    @Override
    public CompletableFuture<MediaDownload> thumbnailStream(String serverName, String mediaId, int width, int height,
            String method, Boolean allowRemote, Boolean animated, Duration timeout) {
        return delegate.thumbnailStreamAsync(serverName, mediaId, width, height, method, allowRemote, animated,
                timeout);
    }

    @Override
    public CompletableFuture<URI> upload(InputStream content, long contentLength, String contentType, String filename) {
        return delegate.uploadAsync(content, contentLength, contentType, filename);
    }

    @Override
    public CompletableFuture<Void> upload(String serverName, String mediaId, InputStream content, long contentLength,
            String contentType, String filename) {
        return delegate.uploadAsync(serverName, mediaId, content, contentLength, contentType, filename);
    }
}
