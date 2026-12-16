package io.github.fherbreteau.matrix_client.core.util;

import java.util.Map;
import java.util.concurrent.CompletableFuture;

import io.github.fherbreteau.matrix_client.core.exception.MatrixException;
import io.github.fherbreteau.matrix_client.core.transport.Request;
import io.github.fherbreteau.matrix_client.core.transport.Response;
import io.github.fherbreteau.matrix_client.core.transport.Transport;

public class DiscoveryTransport implements Transport {

    @Override
    public Response execute(Request request) throws MatrixException {
        String body = request.url().getPath().endsWith(".well-known/matrix/client") ? "discovery" : "{}";
        return new Response(200, Map.of(), body);
    }

    @Override
    public CompletableFuture<Response> executeAsync(Request request) {
        return CompletableFuture.completedFuture(execute(request));
    }
}
