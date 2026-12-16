package io.github.fherbreteau.matrix_client.core.util;

import java.util.Map;
import java.util.concurrent.CompletableFuture;

import io.github.fherbreteau.matrix_client.core.transport.Request;
import io.github.fherbreteau.matrix_client.core.transport.Response;
import io.github.fherbreteau.matrix_client.core.transport.Transport;

public class DummyTransport implements Transport {
    @Override
    public Response execute(Request request) {
        return new Response(200, Map.of(), "{}");
    }

    @Override
    public java.util.concurrent.CompletableFuture<Response> executeAsync(Request request) {
        return CompletableFuture.completedFuture(new Response(200, Map.of(), "{}"));
    }

}
