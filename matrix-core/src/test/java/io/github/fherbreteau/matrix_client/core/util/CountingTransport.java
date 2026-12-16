package io.github.fherbreteau.matrix_client.core.util;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicInteger;

import io.github.fherbreteau.matrix_client.core.transport.Request;
import io.github.fherbreteau.matrix_client.core.transport.Response;
import io.github.fherbreteau.matrix_client.core.transport.Transport;

public class CountingTransport implements Transport {
    private static AtomicInteger closeCount = new AtomicInteger(0);

    @Override
    public Response execute(Request request) {
        throw new UnsupportedOperationException("Not implemented");
    }

    @Override
    public CompletableFuture<Response> executeAsync(Request request) {
        throw new UnsupportedOperationException("Not implemented");
    }

    @Override
    public void close() {
        closeCount.incrementAndGet();
    }

    public static int getCloseCount() {
        return closeCount.get();
    }
}