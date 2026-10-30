package io.github.fherbreteau.matrix_client.core.transport;

import java.util.Locale;
import java.util.Map;

public record HttpResponse(int statusCode, Map<String, String> headers, String body) {

    public HttpResponse {
        headers = headers != null ? Map.copyOf(headers) : Map.of();
    }

    public String getHeader(String name) {
        return headers.get(name.toLowerCase(Locale.ROOT));
    }

    public boolean isSuccess() {
        return statusCode >= 200 && statusCode < 300;
    }
}