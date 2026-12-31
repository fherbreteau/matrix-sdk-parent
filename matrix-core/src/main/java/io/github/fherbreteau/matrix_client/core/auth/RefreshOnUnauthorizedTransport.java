package io.github.fherbreteau.matrix_client.core.auth;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

import io.github.fherbreteau.matrix_client.core.codec.JsonCodec;
import io.github.fherbreteau.matrix_client.core.internal.Futures;
import io.github.fherbreteau.matrix_client.core.internal.LoginMatrixAuthentication;
import io.github.fherbreteau.matrix_client.core.internal.StreamedBodies;
import io.github.fherbreteau.matrix_client.core.internal.model.ErrorBody;
import io.github.fherbreteau.matrix_client.core.transport.Request;
import io.github.fherbreteau.matrix_client.core.transport.Response;
import io.github.fherbreteau.matrix_client.core.transport.StreamingRequest;
import io.github.fherbreteau.matrix_client.core.transport.StreamingResponse;
import io.github.fherbreteau.matrix_client.core.transport.Transport;

/**
 * Retries requests once with refreshed credentials after an {@code M_UNKNOWN_TOKEN} response.
 *
 * <p>
 * This SDK transport decorator has no direct Matrix specification counterpart; when enabled for login-based
 * authentication, it invokes the Matrix refresh endpoint before retrying a request.
 *
 * @spec https://spec.matrix.org/v1.19/client-server-api/#post_matrixclientv3refresh POST /_matrix/client/v3/refresh
 */
public final class RefreshOnUnauthorizedTransport implements Transport {

    private final Transport delegate;
    private final MatrixAuthentication authentication;
    private final JsonCodec codec;

    private RefreshOnUnauthorizedTransport(Transport delegate, MatrixAuthentication authentication, JsonCodec codec) {
        this.delegate = delegate;
        this.authentication = authentication;
        this.codec = codec;
    }

    /**
     * Wraps a transport to retry unauthorized requests when login-based authentication can refresh.
     *
     * @param delegate       underlying transport used to send requests
     * @param authentication authentication strategy whose credentials may be refreshed
     * @param codec          codec used to inspect Matrix error responses
     * @return a refreshing wrapper for login authentication, or {@code delegate} for other strategies
     */
    public static Transport wrap(Transport delegate, MatrixAuthentication authentication, JsonCodec codec) {
        if (authentication instanceof LoginMatrixAuthentication loginAuthentication) {
            return new RefreshOnUnauthorizedTransport(delegate, loginAuthentication, codec);
        }
        return delegate;
    }

    /**
     * Closes the underlying transport.
     */
    @Override
    public void close() {
        delegate.close();
    }

    /**
     * Sends a request and retries it once with refreshed credentials after an {@code M_UNKNOWN_TOKEN} response.
     *
     * @param request request to execute
     * @return the original response or the response from the retry
     * @throws RuntimeException if sending the request or refreshing credentials fails
     */
    @Override
    public Response execute(Request request) {
        Response response = delegate.execute(request);
        if (!isUnknownToken(response)) {
            return response;
        }
        LoginMatrixAuthentication loginAuthentication = (LoginMatrixAuthentication) authentication;
        if (!loginAuthentication.refreshIfUnauthorized(request.headers())) {
            return response;
        }
        Map<String, String> headers = new HashMap<>(request.headers());
        headers.putAll(authentication.buildAuthenticationHeaders(false));
        return delegate
                .execute(new Request(request.method(), request.url(), headers, request.body(), request.binaryBody()));
    }

    /**
     * Asynchronously sends a request and retries it once with refreshed credentials after an {@code M_UNKNOWN_TOKEN}
     * response.
     *
     * @param request request to execute
     * @return a future completed with the original response or the response from the retry
     */
    @Override
    public CompletableFuture<Response> executeAsync(Request request) {
        return Futures.compose(delegate.executeAsync(request), response -> {
            if (!isUnknownToken(response)) {
                return CompletableFuture.completedFuture(response);
            }
            LoginMatrixAuthentication loginAuthentication = (LoginMatrixAuthentication) authentication;
            // The refresh is shared between requests: cancelling this one must not cancel it.
            return Futures.compose(loginAuthentication.refreshIfUnauthorizedAsync(request.headers()).copy(),
                    refreshed -> {
                        if (refreshed == null) {
                            return CompletableFuture.completedFuture(response);
                        }
                        Map<String, String> headers = new HashMap<>(request.headers());
                        headers.putAll(authentication.buildAuthenticationHeaders(false));
                        Request retry = new Request(request.method(), request.url(), headers, request.body(),
                                request.binaryBody());
                        return delegate.executeAsync(retry);
                    });
        });
    }

    /**
     * Indicates whether the underlying transport supports streamed bodies.
     *
     * @return the answer of the underlying transport
     */
    @Override
    public boolean supportsStreaming() {
        return delegate.supportsStreaming();
    }

    /**
     * Sends a streaming request. After an {@code M_UNKNOWN_TOKEN} response the credentials are refreshed, but only a
     * request without a body is sent again: a streamed body can be read once, so its error response is returned.
     *
     * @param request request to execute
     * @return the original response or the response from the retry, which the caller must close
     * @throws RuntimeException if sending the request or refreshing credentials fails
     */
    @Override
    public StreamingResponse executeStreaming(StreamingRequest request) {
        StreamingResponse response = delegate.executeStreaming(request);
        if (response.statusCode() != 401) {
            return response;
        }
        Response error = StreamedBodies.buffer(response);
        LoginMatrixAuthentication loginAuthentication = (LoginMatrixAuthentication) authentication;
        if (!isUnknownToken(error) || !loginAuthentication.refreshIfUnauthorized(request.headers())
                || request.body() != null) {
            return StreamedBodies.replay(error);
        }
        return delegate.executeStreaming(withCurrentCredentials(request));
    }

    /**
     * Asynchronous variant of {@link #executeStreaming(StreamingRequest)}.
     *
     * @param request request to execute
     * @return a future completed with the original response or the response from the retry
     */
    @Override
    public CompletableFuture<StreamingResponse> executeStreamingAsync(StreamingRequest request) {
        return Futures.compose(delegate.executeStreamingAsync(request), response -> {
            if (response.statusCode() != 401) {
                return CompletableFuture.completedFuture(response);
            }
            return Futures.compose(StreamedBodies.readAsync(() -> StreamedBodies.buffer(response)),
                    error -> refreshAndReplay(request, error));
        });
    }

    private CompletableFuture<StreamingResponse> refreshAndReplay(StreamingRequest request, Response error) {
        if (!isUnknownToken(error)) {
            return CompletableFuture.completedFuture(StreamedBodies.replay(error));
        }
        LoginMatrixAuthentication loginAuthentication = (LoginMatrixAuthentication) authentication;
        // The refresh is shared between requests: cancelling this one must not cancel it.
        return Futures.compose(loginAuthentication.refreshIfUnauthorizedAsync(request.headers()).copy(), refreshed -> {
            if (refreshed == null || request.body() != null) {
                return CompletableFuture.completedFuture(StreamedBodies.replay(error));
            }
            return delegate.executeStreamingAsync(withCurrentCredentials(request));
        });
    }

    private StreamingRequest withCurrentCredentials(StreamingRequest request) {
        Map<String, String> headers = new HashMap<>(request.headers());
        headers.putAll(authentication.buildAuthenticationHeaders(false));
        return new StreamingRequest(request.method(), request.url(), headers, null, request.contentLength());
    }

    private boolean isUnknownToken(Response response) {
        if (response.statusCode() != 401 || response.body() == null || response.body().isBlank()) {
            return false;
        }
        try {
            ErrorBody error = codec.deserialize(response.body(), ErrorBody.class);
            return error != null && "M_UNKNOWN_TOKEN".equals(error.errcode());
        } catch (RuntimeException e) {
            return false;
        }
    }
}
