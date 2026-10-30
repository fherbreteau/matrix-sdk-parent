package io.github.fherbreteau.matrix_client.core;

import java.util.HashMap;
import java.util.Map;

import io.github.fherbreteau.matrix_client.core.exception.MatrixException;
import io.github.fherbreteau.matrix_client.core.exception.NotFoundMatrixException;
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
            throw new NotFoundMatrixException("M_NOT_FOUND", "not found");
        }
        return found;
    }
}
