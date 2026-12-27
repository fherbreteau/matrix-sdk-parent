package io.github.fherbreteau.matrix_client.core.internal;

import static java.lang.System.Logger.Level.WARNING;

import java.util.concurrent.CompletableFuture;

import io.github.fherbreteau.matrix_client.core.codec.JsonCodec;
import io.github.fherbreteau.matrix_client.core.transport.Method;
import io.github.fherbreteau.matrix_client.core.transport.Request;
import io.github.fherbreteau.matrix_client.core.transport.Response;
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
        return delegate.executeAsync(request).thenApply(response -> {
            afterResponse(request, response);
            return response;
        });
    }

    @Override
    public void close() {
        delegate.close();
    }

    private void afterResponse(Request request, Response response) {
        if (request.method() != Method.POST || !request.url().getPath().endsWith("/_matrix/client/v3/login")
                || !response.isSuccess()) {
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
