package io.github.fherbreteau.matrix_client.core.internal;

import static java.lang.System.Logger.Level.WARNING;

import java.net.URI;
import java.util.concurrent.CompletableFuture;

import io.github.fherbreteau.matrix_client.core.codec.JsonCodec;
import io.github.fherbreteau.matrix_client.core.transport.Method;
import io.github.fherbreteau.matrix_client.core.transport.Request;
import io.github.fherbreteau.matrix_client.core.transport.Response;
import io.github.fherbreteau.matrix_client.core.transport.StreamingRequest;
import io.github.fherbreteau.matrix_client.core.transport.StreamingResponse;
import io.github.fherbreteau.matrix_client.core.transport.Transport;
import io.github.fherbreteau.matrix_client.model.auth.LoginResponse;

/**
 * Transport given to the authentication strategy, which reads the server versions again after each successful
 * {@code POST /login}. A token refresh does not.
 */
final class LoginAwareTransport implements Transport {

    private static final System.Logger LOGGER = System.getLogger(LoginAwareTransport.class.getName());

    private final Transport delegate;
    private final JsonCodec codec;
    private final ServerCompatibility compatibility;

    LoginAwareTransport(Transport delegate, JsonCodec codec, ServerCompatibility compatibility) {
        this.delegate = delegate;
        this.codec = codec;
        this.compatibility = compatibility;
    }

    @Override
    public Response execute(Request request) {
        Response response = delegate.execute(request);
        afterResponse(request, response);
        return response;
    }

    @Override
    public CompletableFuture<Response> executeAsync(Request request) {
        CompletableFuture<Response> future = delegate.executeAsync(request);
        if (!isLogin(request.method(), request.url())) {
            return future;
        }
        // Reading the server versions again blocks, which the thread of the transport must not do.
        return Futures.compose(future, response -> StreamedBodies.readAsync(() -> {
            afterResponse(request, response);
            return response;
        }));
    }

    @Override
    public boolean supportsStreaming() {
        return delegate.supportsStreaming();
    }

    @Override
    public StreamingResponse executeStreaming(StreamingRequest request) {
        StreamingResponse response = delegate.executeStreaming(request);
        return isLogin(request.method(), request.url()) ? afterLogin(request, response) : response;
    }

    @Override
    public CompletableFuture<StreamingResponse> executeStreamingAsync(StreamingRequest request) {
        CompletableFuture<StreamingResponse> future = delegate.executeStreamingAsync(request);
        if (!isLogin(request.method(), request.url())) {
            return future;
        }
        return Futures.compose(future, response -> StreamedBodies.readAsync(() -> afterLogin(request, response)));
    }

    @Override
    public void close() {
        delegate.close();
    }

    // A login answer is small: it is read here, then given back to the caller.
    private StreamingResponse afterLogin(StreamingRequest request, StreamingResponse response) {
        Response buffered = StreamedBodies.buffer(response);
        afterResponse(new Request(request.method(), request.url(), request.headers(), null), buffered);
        return StreamedBodies.replay(buffered);
    }

    private static boolean isLogin(Method method, URI url) {
        return method == Method.POST && url.getPath().endsWith("/_matrix/client/v3/login");
    }

    private void afterResponse(Request request, Response response) {
        if (!isLogin(request.method(), request.url()) || !response.isSuccess()) {
            return;
        }
        LoginResponse session;
        try {
            session = codec.deserialize(response.body(), LoginResponse.class);
        } catch (RuntimeException failure) {
            // The authentication strategy decodes the same body and reports the failure to the caller.
            LOGGER.log(WARNING, "Could not decode the login response, server versions not read again", failure);
            return;
        }
        compatibility.refresh(session.accessToken());
    }
}
