package io.github.fherbreteau.matrix_client.core.transport;

import java.net.URI;
import java.util.Map;

public record HttpRequest(HttpMethod method, URI url, Map<String, String> headers, String body) {

    public HttpRequest {
        headers = headers != null ? Map.copyOf(headers) : Map.of();
    }
}