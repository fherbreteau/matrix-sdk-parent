package io.github.fherbreteau.matrix_client.core.internal;

import static java.lang.System.Logger.Level.INFO;
import static java.lang.System.Logger.Level.WARNING;

import java.io.InputStream;
import java.net.URI;
import java.time.Duration;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;

import io.github.fherbreteau.matrix_client.core.MediaDownload;
import io.github.fherbreteau.matrix_client.core.MediaManagement;
import io.github.fherbreteau.matrix_client.core.auth.MatrixAuthentication;
import io.github.fherbreteau.matrix_client.core.codec.JsonCodec;
import io.github.fherbreteau.matrix_client.core.exception.MatrixException;
import io.github.fherbreteau.matrix_client.core.exception.UnsupportedStreamingMatrixException;
import io.github.fherbreteau.matrix_client.core.internal.model.ContentUriResponse;
import io.github.fherbreteau.matrix_client.core.internal.model.MediaConfigResponse;
import io.github.fherbreteau.matrix_client.core.transport.Method;
import io.github.fherbreteau.matrix_client.core.transport.Response;
import io.github.fherbreteau.matrix_client.core.transport.StreamingRequest;
import io.github.fherbreteau.matrix_client.core.transport.StreamingResponse;
import io.github.fherbreteau.matrix_client.core.transport.Transport;
import io.github.fherbreteau.matrix_client.model.media.CreateContentResponse;
import io.github.fherbreteau.matrix_client.model.media.UrlPreviewResponse;

public class MediaManagementImpl implements MediaManagement {

    private static final System.Logger LOGGER = System.getLogger(MediaManagementImpl.class.getName());

    private static final String UPLOAD_ENDPOINT = "/_matrix/media/v3/upload";
    private static final String RESERVED_UPLOAD_ENDPOINT = UPLOAD_ENDPOINT + "/{serverName}/{mediaId}";

    private static final String AUTHENTICATED_PREFIX = "/_matrix/client/v1/media/";
    private static final String DEPRECATED_PREFIX = "/_matrix/media/v3/";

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
        return fetch(configCall());
    }

    CompletableFuture<Long> getConfigAsync() {
        return fetchAsync(this::configCall);
    }

    @Override
    public Response download(String serverName, String mediaId, Boolean allowRemote) {
        return fetch(downloadCall(serverName, mediaId, allowRemote));
    }

    CompletableFuture<Response> downloadAsync(String serverName, String mediaId, Boolean allowRemote) {
        return fetchAsync(() -> downloadCall(serverName, mediaId, allowRemote));
    }

    @Override
    public Response download(String serverName, String mediaId, String fileName, Boolean allowRemote) {
        return fetch(downloadCall(serverName, mediaId, fileName, allowRemote));
    }

    CompletableFuture<Response> downloadAsync(String serverName, String mediaId, String fileName, Boolean allowRemote) {
        return fetchAsync(() -> downloadCall(serverName, mediaId, fileName, allowRemote));
    }

    @Override
    public Response thumbnail(String serverName, String mediaId, int width, int height, String method,
            Boolean allowRemote, Boolean animated) {
        return fetch(thumbnailCall(serverName, mediaId, width, height, method, allowRemote, animated));
    }

    CompletableFuture<Response> thumbnailAsync(String serverName, String mediaId, int width, int height, String method,
            Boolean allowRemote, Boolean animated) {
        return fetchAsync(() -> thumbnailCall(serverName, mediaId, width, height, method, allowRemote, animated));
    }

    @Override
    public UrlPreviewResponse previewUrl(String url, Long timestamp) {
        return fetch(previewUrlCall(url, timestamp));
    }

    CompletableFuture<UrlPreviewResponse> previewUrlAsync(String url, Long timestamp) {
        return fetchAsync(() -> previewUrlCall(url, timestamp));
    }

    @Override
    public MediaDownload downloadStream(String serverName, String mediaId, Boolean allowRemote, Duration timeout) {
        return stream(downloadStreamCall(serverName, mediaId, allowRemote, timeout));
    }

    CompletableFuture<MediaDownload> downloadStreamAsync(String serverName, String mediaId, Boolean allowRemote,
            Duration timeout) {
        return streamAsync(() -> downloadStreamCall(serverName, mediaId, allowRemote, timeout));
    }

    @Override
    public MediaDownload downloadStream(String serverName, String mediaId, String fileName, Boolean allowRemote,
            Duration timeout) {
        return stream(downloadStreamCall(serverName, mediaId, fileName, allowRemote, timeout));
    }

    CompletableFuture<MediaDownload> downloadStreamAsync(String serverName, String mediaId, String fileName,
            Boolean allowRemote, Duration timeout) {
        return streamAsync(() -> downloadStreamCall(serverName, mediaId, fileName, allowRemote, timeout));
    }

    @Override
    public MediaDownload thumbnailStream(String serverName, String mediaId, int width, int height, String method,
            Boolean allowRemote, Boolean animated, Duration timeout) {
        return stream(thumbnailStreamCall(serverName, mediaId, width, height, method, allowRemote, animated, timeout));
    }

    @SuppressWarnings("java:S107") // the parameters of thumbnail, plus the timeout
    CompletableFuture<MediaDownload> thumbnailStreamAsync(String serverName, String mediaId, int width, int height,
            String method, Boolean allowRemote, Boolean animated, Duration timeout) {
        return streamAsync(
                () -> thumbnailStreamCall(serverName, mediaId, width, height, method, allowRemote, animated, timeout));
    }

    @Override
    public URI upload(InputStream content, long contentLength, String contentType, String filename) {
        StreamingRequest request = uploadStreamRequest(content, contentLength, contentType, filename);
        return contentUri(successful(StreamedBodies.buffer(transport.executeStreaming(request))));
    }

    CompletableFuture<URI> uploadAsync(InputStream content, long contentLength, String contentType, String filename) {
        return Futures.apply(sendStreamAsync(() -> uploadStreamRequest(content, contentLength, contentType, filename)),
                this::contentUri);
    }

    @Override
    public void upload(String serverName, String mediaId, InputStream content, long contentLength, String contentType,
            String filename) {
        StreamingRequest request = uploadStreamRequest(serverName, mediaId, content, contentLength, contentType,
                filename);
        successful(StreamedBodies.buffer(transport.executeStreaming(request)));
    }

    CompletableFuture<Void> uploadAsync(String serverName, String mediaId, InputStream content, long contentLength,
            String contentType, String filename) {
        return Futures.apply(
                sendStreamAsync(
                        () -> uploadStreamRequest(serverName, mediaId, content, contentLength, contentType, filename)),
                response -> null);
    }

    @Override
    public CreateContentResponse createContent() {
        return createContentCall().execute(transport);
    }

    ApiCall<CreateContentResponse> createContentCall() {
        URI uri = UriBuilder.fromBase(baseUri).path("/_matrix/media/v1/create").build();
        return ApiCall.post(uri, authentication.buildAuthenticationHeaders(true), "{}",
                response -> codec.deserialize(successful(response).body(), CreateContentResponse.class));
    }

    @Override
    public URI upload(String content, String contentType, String filename) {
        return uploadCall(content, contentType, filename).execute(transport);
    }

    ApiCall<URI> uploadCall(String content, String contentType, String filename) {
        URI uri = uploadUri(UPLOAD_ENDPOINT, filename);
        return ApiCall.post(uri, uploadHeaders(contentType), Objects.requireNonNull(content), this::contentUri);
    }

    @Override
    public void upload(String serverName, String mediaId, String content, String contentType, String filename) {
        uploadCall(serverName, mediaId, content, contentType, filename).execute(transport);
    }

    ApiCall<Void> uploadCall(String serverName, String mediaId, String content, String contentType, String filename) {
        URI uri = uploadUri(RESERVED_UPLOAD_ENDPOINT, filename, Objects.requireNonNull(serverName),
                Objects.requireNonNull(mediaId));
        return ApiCall.put(uri, uploadHeaders(contentType), Objects.requireNonNull(content), this::discardBody);
    }

    @Override
    public URI upload(byte[] content, String contentType, String filename) {
        return uploadCall(content, contentType, filename).execute(transport);
    }

    ApiCall<URI> uploadCall(byte[] content, String contentType, String filename) {
        URI uri = uploadUri(UPLOAD_ENDPOINT, filename);
        return ApiCall.postBinary(uri, uploadHeaders(contentType), Objects.requireNonNull(content), this::contentUri);
    }

    @Override
    public void upload(String serverName, String mediaId, byte[] content, String contentType, String filename) {
        uploadCall(serverName, mediaId, content, contentType, filename).execute(transport);
    }

    ApiCall<Void> uploadCall(String serverName, String mediaId, byte[] content, String contentType, String filename) {
        URI uri = uploadUri(RESERVED_UPLOAD_ENDPOINT, filename, Objects.requireNonNull(serverName),
                Objects.requireNonNull(mediaId));
        return ApiCall.putBinary(uri, uploadHeaders(contentType), Objects.requireNonNull(content), this::discardBody);
    }

    private MediaCall<Long> configCall() {
        return mediaCall("config", builder -> {
        }, false, response -> codec.deserialize(response.body(), MediaConfigResponse.class).mUploadSize());
    }

    private MediaCall<Response> downloadCall(String serverName, String mediaId, Boolean allowRemote) {
        return mediaCall("download/{serverName}/{mediaId}", allowRemoteQuery(allowRemote), true, Function.identity(),
                Objects.requireNonNull(serverName), Objects.requireNonNull(mediaId));
    }

    private MediaCall<Response> downloadCall(String serverName, String mediaId, String fileName, Boolean allowRemote) {
        return mediaCall("download/{serverName}/{mediaId}/{fileName}", allowRemoteQuery(allowRemote), true,
                Function.identity(), Objects.requireNonNull(serverName), Objects.requireNonNull(mediaId),
                Objects.requireNonNull(fileName));
    }

    private MediaCall<Response> thumbnailCall(String serverName, String mediaId, int width, int height, String method,
            Boolean allowRemote, Boolean animated) {
        return mediaCall("thumbnail/{serverName}/{mediaId}",
                thumbnailQuery(width, height, method, allowRemote, animated), true, Function.identity(),
                Objects.requireNonNull(serverName), Objects.requireNonNull(mediaId));
    }

    private MediaCall<UrlPreviewResponse> previewUrlCall(String url, Long timestamp) {
        Objects.requireNonNull(url);
        return mediaCall("preview_url", builder -> {
            builder.queryParam("url", url);
            if (timestamp != null) {
                builder.queryParam("ts", timestamp);
            }
        }, false, response -> codec.deserialize(response.body(), UrlPreviewResponse.class));
    }

    private MediaCall<Void> downloadStreamCall(String serverName, String mediaId, Boolean allowRemote,
            Duration timeout) {
        return streamCall("download/{serverName}/{mediaId}", downloadQuery(allowRemote, timeout),
                Objects.requireNonNull(serverName), Objects.requireNonNull(mediaId));
    }

    private MediaCall<Void> downloadStreamCall(String serverName, String mediaId, String fileName, Boolean allowRemote,
            Duration timeout) {
        return streamCall("download/{serverName}/{mediaId}/{fileName}", downloadQuery(allowRemote, timeout),
                Objects.requireNonNull(serverName), Objects.requireNonNull(mediaId), Objects.requireNonNull(fileName));
    }

    @SuppressWarnings("java:S107") // the parameters of thumbnail, plus the timeout
    private MediaCall<Void> thumbnailStreamCall(String serverName, String mediaId, int width, int height, String method,
            Boolean allowRemote, Boolean animated, Duration timeout) {
        Consumer<UriBuilder> query = thumbnailQuery(width, height, method, allowRemote, animated)
                .andThen(timeoutQuery(timeout));
        return streamCall("thumbnail/{serverName}/{mediaId}", query, Objects.requireNonNull(serverName),
                Objects.requireNonNull(mediaId));
    }

    private StreamingRequest uploadStreamRequest(InputStream content, long contentLength, String contentType,
            String filename) {
        return streamingRequest(Method.POST, uploadUri(UPLOAD_ENDPOINT, filename), content, contentLength, contentType);
    }

    private StreamingRequest uploadStreamRequest(String serverName, String mediaId, InputStream content,
            long contentLength, String contentType, String filename) {
        URI uri = uploadUri(RESERVED_UPLOAD_ENDPOINT, filename, Objects.requireNonNull(serverName),
                Objects.requireNonNull(mediaId));
        return streamingRequest(Method.PUT, uri, content, contentLength, contentType);
    }

    private Consumer<UriBuilder> thumbnailQuery(int width, int height, String method, Boolean allowRemote,
            Boolean animated) {
        if (width <= 0 || height <= 0) {
            throw new IllegalArgumentException("Thumbnail dimensions must be positive");
        }
        Objects.requireNonNull(method);
        if (animated != null) {
            compatibility.checkParameter(ServerFeature.ANIMATED_THUMBNAILS, "animated");
        }
        return builder -> {
            builder.queryParam("width", width).queryParam("height", height).queryParam("method", method);
            if (allowRemote != null) {
                builder.queryParam("allow_remote", allowRemote);
            }
            if (animated != null) {
                builder.queryParam("animated", animated);
            }
        };
    }

    private static Consumer<UriBuilder> allowRemoteQuery(Boolean allowRemote) {
        return builder -> {
            if (allowRemote != null) {
                builder.queryParam("allow_remote", allowRemote);
            }
        };
    }

    private static Consumer<UriBuilder> downloadQuery(Boolean allowRemote, Duration timeout) {
        return allowRemoteQuery(allowRemote).andThen(timeoutQuery(timeout));
    }

    private static Consumer<UriBuilder> timeoutQuery(Duration timeout) {
        if (timeout != null && timeout.isNegative()) {
            throw new IllegalArgumentException("Timeout must not be negative");
        }
        return builder -> {
            if (timeout != null) {
                builder.queryParam("timeout_ms", timeout.toMillis());
            }
        };
    }

    private <T> MediaCall<T> mediaCall(String path, Consumer<UriBuilder> query, boolean required,
            Function<Response, T> reader, Object... pathValues) {
        Map<String, String> headers = authentication.buildAuthenticationHeaders(required);
        return new MediaCall<>(path, prefix -> mediaUri(prefix + path, query, pathValues), headers,
                compatibility.supports(ServerFeature.AUTHENTICATED_MEDIA), reader);
    }

    private MediaCall<Void> streamCall(String path, Consumer<UriBuilder> query, Object... pathValues) {
        requireStreaming();
        Map<String, String> headers = authentication.buildAuthenticationHeaders(true);
        return new MediaCall<>(path, prefix -> mediaUri(prefix + path, query, pathValues), headers,
                compatibility.supports(ServerFeature.AUTHENTICATED_MEDIA), response -> null);
    }

    private <T> T fetch(MediaCall<T> call) {
        return call.reader()
                .apply(withFallback(call, prefix -> transport.get(call.uri().apply(prefix), call.headers())));
    }

    private <T> CompletableFuture<T> fetchAsync(Supplier<MediaCall<T>> prepare) {
        return Futures.unwrap(Futures.compose(StreamedBodies.readAsync(prepare),
                call -> Futures.apply(
                        withFallbackAsync(call, prefix -> transport.getAsync(call.uri().apply(prefix), call.headers())),
                        call.reader())));
    }

    private MediaDownload stream(MediaCall<?> call) {
        AtomicReference<StreamingResponse> success = new AtomicReference<>();
        withFallback(call, prefix -> {
            StreamingResponse response = transport.executeStreaming(streamingGet(call, prefix));
            if (!isSuccess(response.statusCode())) {
                return StreamedBodies.buffer(response);
            }
            success.set(response);
            return new Response(response.statusCode(), response.headers(), null);
        });
        return new MediaDownload(success.get().headers(), success.get().body());
    }

    private CompletableFuture<MediaDownload> streamAsync(Supplier<MediaCall<Void>> prepare) {
        AtomicReference<StreamingResponse> success = new AtomicReference<>();
        CompletableFuture<MediaDownload> result = Futures.unwrap(Futures.compose(StreamedBodies.readAsync(prepare),
                call -> Futures.apply(withFallbackAsync(call, prefix -> Futures
                        .compose(transport.executeStreamingAsync(streamingGet(call, prefix)), response -> {
                            if (!isSuccess(response.statusCode())) {
                                return StreamedBodies.readAsync(() -> StreamedBodies.buffer(response));
                            }
                            success.set(response);
                            return CompletableFuture
                                    .completedFuture(new Response(response.statusCode(), response.headers(), null));
                        })), response -> new MediaDownload(success.get().headers(), success.get().body()))));
        // Nobody else can close the body of a download that was cancelled after its response arrived.
        result.whenComplete((download, failure) -> {
            StreamingResponse response = success.get();
            if (failure != null && response != null) {
                response.close();
            }
        });
        return result;
    }

    private static StreamingRequest streamingGet(MediaCall<?> call, String prefix) {
        return new StreamingRequest(Method.GET, call.uri().apply(prefix), call.headers(), null, -1);
    }

    private void requireStreaming() {
        if (!transport.supportsStreaming()) {
            throw new UnsupportedStreamingMatrixException();
        }
    }

    /**
     * Calls an authenticated media endpoint, or its deprecated {@code /_matrix/media/v3} form on a server which does
     * not support it. Both are {@code GET} requests, and the second one is only sent after {@code M_UNRECOGNIZED},
     * which proves that the first one was not processed. Returns the successful response, or throws.
     */
    private Response withFallback(MediaCall<?> call, Function<String, Response> send) {
        if (call.authenticated()) {
            compatibility.checkEndpoint(ServerFeature.AUTHENTICATED_MEDIA);
            Response response = send.apply(AUTHENTICATED_PREFIX);
            if (isRecognized(response)) {
                return response;
            }
        }
        LOGGER.log(INFO, "Using the deprecated endpoint /_matrix/media/v3/{0}", call.path());
        return successful(send.apply(DEPRECATED_PREFIX));
    }

    private CompletableFuture<Response> withFallbackAsync(MediaCall<?> call,
            Function<String, CompletableFuture<Response>> send) {
        if (!call.authenticated()) {
            return deprecatedAsync(call, send);
        }
        // The server versions are known once the call was prepared, so this does not block.
        compatibility.checkEndpoint(ServerFeature.AUTHENTICATED_MEDIA);
        return Futures.compose(send.apply(AUTHENTICATED_PREFIX),
                response -> isRecognized(response) ? CompletableFuture.completedFuture(response)
                        : deprecatedAsync(call, send));
    }

    private CompletableFuture<Response> deprecatedAsync(MediaCall<?> call,
            Function<String, CompletableFuture<Response>> send) {
        LOGGER.log(INFO, "Using the deprecated endpoint /_matrix/media/v3/{0}", call.path());
        return Futures.apply(send.apply(DEPRECATED_PREFIX), this::successful);
    }

    /** Tells whether the server processed an authenticated media request, and throws when it failed. */
    private boolean isRecognized(Response response) {
        if (response.isSuccess()) {
            return true;
        }
        MatrixException failure = handler.handleException(response);
        if (!"M_UNRECOGNIZED".equals(failure.getCode())) {
            throw failure;
        }
        LOGGER.log(WARNING,
                "Authenticated media is not recognized by the server, retrying once with " + "/_matrix/media/v3",
                failure);
        return false;
    }

    private Response successful(Response response) {
        if (response.isSuccess()) {
            return response;
        }
        throw handler.handleException(response);
    }

    private Void discardBody(Response response) {
        successful(response);
        return null;
    }

    private URI contentUri(Response response) {
        return codec.deserialize(successful(response).body(), ContentUriResponse.class).contentUri();
    }

    private URI mediaUri(String path, Consumer<UriBuilder> query, Object[] pathValues) {
        UriBuilder builder = UriBuilder.fromBase(baseUri).path(path, pathValues);
        query.accept(builder);
        return builder.build();
    }

    private StreamingRequest streamingRequest(Method method, URI uri, InputStream content, long contentLength,
            String contentType) {
        Objects.requireNonNull(content);
        requireStreaming();
        return new StreamingRequest(method, uri, uploadHeaders(contentType), content, contentLength);
    }

    private CompletableFuture<Response> sendStreamAsync(Supplier<StreamingRequest> prepare) {
        CompletableFuture<Response> response = Futures.compose(
                Futures.compose(StreamedBodies.readAsync(prepare), transport::executeStreamingAsync),
                streamed -> StreamedBodies.readAsync(() -> StreamedBodies.buffer(streamed)));
        return Futures.unwrap(Futures.apply(response, this::successful));
    }

    private static boolean isSuccess(int statusCode) {
        return statusCode >= 200 && statusCode < 300;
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

    /**
     * A media request which may be sent to the authenticated or to the deprecated endpoints.
     *
     * @param uri           builds the URI from the prefix of the endpoints
     * @param authenticated whether the authenticated endpoint is tried first
     */
    private record MediaCall<T>(String path, Function<String, URI> uri, Map<String, String> headers,
            boolean authenticated, Function<Response, T> reader) {
    }
}
