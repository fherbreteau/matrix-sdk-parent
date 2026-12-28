package io.github.fherbreteau.matrix_client.core;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

import io.github.fherbreteau.matrix_client.core.exception.MatrixException;
import io.github.fherbreteau.matrix_client.core.transport.Request;
import io.github.fherbreteau.matrix_client.core.transport.Response;
import io.github.fherbreteau.matrix_client.core.transport.Transport;

public class TransportTester implements Transport {

    private Map<Request, Response> responses = new HashMap<>();

    public void registerRequestResponse(Request request, Response response) {
        responses.put(request, response);
    }

    public void reset() {
        responses.clear();
    }

    @Override
    public Response execute(Request request) throws MatrixException {
        Response found = responses.get(request);
        if (found == null && request.url().getPath().endsWith("/_matrix/client/versions")) {
            return new Response(200, Map.of(), JsonCodecTester.SUPPORTED_VERSIONS);
        }
        if (found == null) {
            return new Response(404, Map.of(), "");
        }
        return found;
    }

    @Override
    public CompletableFuture<Response> executeAsync(Request request) {
        Response response = execute(request);
        return CompletableFuture.completedFuture(response);
    }
}
