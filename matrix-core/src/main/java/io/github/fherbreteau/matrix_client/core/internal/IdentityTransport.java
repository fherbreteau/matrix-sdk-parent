package io.github.fherbreteau.matrix_client.core.internal;

import java.net.URI;
import java.util.concurrent.CompletableFuture;

import io.github.fherbreteau.matrix_client.core.transport.Request;
import io.github.fherbreteau.matrix_client.core.transport.Response;
import io.github.fherbreteau.matrix_client.core.transport.Transport;

/**
 * Adds the identity assertion parameters of one virtual user to every authenticated request. Requests sent without
 * authentication, such as discovery, are left unchanged.
 *
 * @spec https://spec.matrix.org/v1.19/application-service-api/#identity-assertion Identity assertion
 */
final class IdentityTransport implements Transport {

    private final Transport delegate;
    private final String query;

    private IdentityTransport(Transport delegate, String query) {
        this.delegate = delegate;
        this.query = query;
    }

    static Transport wrap(Transport delegate, RequestIdentity identity) {
        if (identity.userId() == null) {
            return delegate;
        }
        String query = "user_id=" + UriBuilder.encodeQueryParamPart(identity.userId().value());
        if (identity.deviceId() != null) {
            query += "&device_id=" + UriBuilder.encodeQueryParamPart(identity.deviceId().value());
        }
        return new IdentityTransport(delegate, query);
    }

    @Override
    public Response execute(Request request) {
        return delegate.execute(assertIdentity(request));
    }

    @Override
    public CompletableFuture<Response> executeAsync(Request request) {
        return delegate.executeAsync(assertIdentity(request));
    }

    @Override
    public void close() {
        delegate.close();
    }

    private Request assertIdentity(Request request) {
        if (!request.headers().containsKey("Authorization")) {
            return request;
        }
        String separator = request.url().getRawQuery() == null ? "?" : "&";
        URI url = URI.create(request.url() + separator + query);
        return new Request(request.method(), url, request.headers(), request.body(), request.binaryBody());
    }
}
