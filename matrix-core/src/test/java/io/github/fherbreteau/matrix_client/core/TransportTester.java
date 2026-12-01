package io.github.fherbreteau.matrix_client.core;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

import io.github.fherbreteau.matrix_client.core.exception.MatrixException;
import io.github.fherbreteau.matrix_client.core.transport.HttpRequest;
import io.github.fherbreteau.matrix_client.core.transport.HttpResponse;
import io.github.fherbreteau.matrix_client.core.transport.HttpTransport;

public class TransportTester implements HttpTransport {

    private Map<HttpRequest, HttpResponse> responses = new HashMap<>();

    public void registerRequestResponse(HttpRequest request, HttpResponse response) {
        responses.put(request, response);
    }

    public void reset() {
        responses.clear();
    }

    @Override
    public HttpResponse execute(HttpRequest request) throws MatrixException {
        HttpResponse found = responses.get(request);
        if (found == null) {
            return new HttpResponse(404, Map.of(), "");
        }
        return found;
    }

    @Override
    public CompletableFuture<HttpResponse> executeAsync(HttpRequest request) {
        HttpResponse response = execute(request);
        return CompletableFuture.completedFuture(response);
    }
}
