package io.github.fherbreteau.matrix_client.core.async;

import java.io.ByteArrayInputStream;
import java.lang.reflect.Method;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

import io.github.fherbreteau.matrix_client.core.MatrixClient;
import io.github.fherbreteau.matrix_client.core.RoomManagement;
import io.github.fherbreteau.matrix_client.core.appservice.ApplicationService;
import io.github.fherbreteau.matrix_client.core.auth.MatrixAuthentication;
import io.github.fherbreteau.matrix_client.core.codec.JsonCodec;
import io.github.fherbreteau.matrix_client.core.codec.JsonSerializationMode;
import io.github.fherbreteau.matrix_client.core.codec.TypeRef;
import io.github.fherbreteau.matrix_client.core.internal.ApplicationServiceImpl;
import io.github.fherbreteau.matrix_client.core.internal.MatrixClientImpl;
import io.github.fherbreteau.matrix_client.core.transport.Request;
import io.github.fherbreteau.matrix_client.core.transport.Response;
import io.github.fherbreteau.matrix_client.core.transport.StreamingRequest;
import io.github.fherbreteau.matrix_client.core.transport.StreamingResponse;
import io.github.fherbreteau.matrix_client.core.transport.Transport;
import io.github.fherbreteau.matrix_client.model.RoomId;
import io.github.fherbreteau.matrix_client.model.UserId;
import io.github.fherbreteau.matrix_client.model.discovery.VersionsResponse;

/**
 * Transport and codec answering every request with the same status. A successful body decodes to a sample of the
 * requested type.
 */
final class Homeserver implements Transport, JsonCodec {

    private final int status;
    private final List<String> requests = new CopyOnWriteArrayList<>();
    private final LinkedBlockingQueue<CompletableFuture<?>> pending = new LinkedBlockingQueue<>();
    private volatile boolean hanging;

    Homeserver(int status) {
        this.status = status;
    }

    Object blocking(Class<?> surface) throws ReflectiveOperationException {
        if (surface == ApplicationService.class) {
            return applicationService();
        }
        MatrixClient client = new MatrixClientImpl(URI.create("https://example.org"), false, this, this,
                (baseUri, codec, transport) -> new FixedAuthentication());
        requests.clear();
        if (surface == MatrixClient.class) {
            return client;
        }
        if (surface == RoomManagement.class) {
            return client.getRoomById(RoomId.of("!room:example.org"));
        }
        for (Method accessor : MatrixClient.class.getMethods()) {
            if (accessor.getReturnType() == surface && accessor.getParameterCount() == 0) {
                return accessor.invoke(client);
            }
        }
        throw new IllegalStateException("No accessor for " + surface);
    }

    private static final class FixedAuthentication implements MatrixAuthentication {

        @Override
        public boolean isAuthenticated() {
            return true;
        }

        @Override
        public Map<String, String> buildAuthenticationHeaders(boolean required) {
            return Map.of("Authorization", "Bearer token");
        }

        @Override
        public UserId userId() {
            return UserId.of("@alice:example.org");
        }
    }

    Object asynchronous(Class<?> surface) throws ReflectiveOperationException {
        if (surface == ApplicationService.class) {
            return applicationService().async();
        }
        AsyncMatrixClient client = ((MatrixClient) blocking(MatrixClient.class)).async();
        if (surface == MatrixClient.class) {
            return client;
        }
        if (surface == RoomManagement.class) {
            return client.getRoomById(RoomId.of("!room:example.org"));
        }
        for (Method accessor : AsyncMatrixClient.class.getMethods()) {
            if (accessor.getReturnType() == Surfaces.pairs().get(surface) && accessor.getParameterCount() == 0) {
                return accessor.invoke(client);
            }
        }
        throw new IllegalStateException("No accessor for " + surface);
    }

    private ApplicationService applicationService() {
        ApplicationService service = new ApplicationServiceImpl(URI.create("https://example.org"), false, this, this,
                "as-token", false);
        requests.clear();
        return service;
    }

    /** Leaves the following asynchronous requests unanswered. */
    void hang() {
        hanging = true;
    }

    /** Returns the future of the first unanswered request, or {@code null} if none is sent. */
    CompletableFuture<?> inFlight() throws InterruptedException {
        return pending.poll(2, TimeUnit.SECONDS);
    }

    List<String> requests() {
        return List.copyOf(requests);
    }

    @Override
    public Response execute(Request request) {
        requests.add(request.method() + " " + request.url() + " " + request.headers() + " " + request.body() + " "
                + Arrays.toString(request.binaryBody()));
        if (request.url().getPath().endsWith("/_matrix/client/versions")) {
            return new Response(200, Map.of(), "versions");
        }
        return new Response(status, Map.of(), "body");
    }

    @Override
    public CompletableFuture<Response> executeAsync(Request request) {
        if (hanging) {
            CompletableFuture<Response> future = new CompletableFuture<>();
            pending.add(future);
            return future;
        }
        return CompletableFuture.completedFuture(execute(request));
    }

    @Override
    public boolean supportsStreaming() {
        return true;
    }

    @Override
    public StreamingResponse executeStreaming(StreamingRequest request) {
        requests.add(request.method() + " " + request.url() + " " + request.headers() + " " + request.contentLength());
        return new StreamingResponse(status, Map.of(),
                new ByteArrayInputStream("body".getBytes(StandardCharsets.UTF_8)));
    }

    @Override
    public CompletableFuture<StreamingResponse> executeStreamingAsync(StreamingRequest request) {
        if (hanging) {
            CompletableFuture<StreamingResponse> future = new CompletableFuture<>();
            pending.add(future);
            return future;
        }
        return CompletableFuture.completedFuture(executeStreaming(request));
    }

    @Override
    public <T> T deserialize(String json, Class<T> type) {
        if (type == VersionsResponse.class) {
            return type.cast(new VersionsResponse(Map.of(), List.of("v1.10", "v1.19")));
        }
        return type.cast(Samples.of(type));
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T> T deserialize(String json, TypeRef<T> type) {
        return (T) Samples.of(type.type());
    }

    @Override
    public <T> String serialize(T value) {
        return String.valueOf(value);
    }

    @Override
    public <T> String serialize(T value, JsonSerializationMode mode) {
        return serialize(value);
    }
}
