package io.github.fherbreteau.matrix_client.core.transport;

import java.net.URI;
import java.util.Map;

import io.github.fherbreteau.matrix_client.core.exception.MatrixException;

public interface HttpTransport {

    default HttpResponse get(URI url, Map<String, String> headers) {
        return execute(new HttpRequest(HttpMethod.GET, url, headers, null));
    }

    default HttpResponse post(URI url, Map<String, String> headers, String body) {
        return execute(new HttpRequest(HttpMethod.POST, url, headers, body));
    }

    default HttpResponse put(URI url, Map<String, String> headers, String body) {
        return execute(new HttpRequest(HttpMethod.PUT, url, headers, body));
    }

    default HttpResponse patch(URI url, Map<String, String> headers, String body) {
        return execute(new HttpRequest(HttpMethod.PATCH, url, headers, body));
    }

    default HttpResponse delete(URI url, Map<String, String> headers) {
        return execute(new HttpRequest(HttpMethod.DELETE, url, headers, null));
    }

    HttpResponse execute(HttpRequest request) throws MatrixException;
}