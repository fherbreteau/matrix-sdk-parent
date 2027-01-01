package io.github.fherbreteau.matrix_client.core.internal;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.URI;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.function.Function;

import io.github.fherbreteau.matrix_client.core.transport.Method;
import io.github.fherbreteau.matrix_client.core.transport.Request;
import io.github.fherbreteau.matrix_client.core.transport.Response;
import io.github.fherbreteau.matrix_client.core.transport.Transport;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ApiCallTest {

    private static final URI URL = URI.create("https://example.org");
    private static final Map<String, String> HEADERS = Map.of();
    private static final Function<Response, Integer> STATUS = Response::statusCode;

    private final List<String> used = new ArrayList<>();

    private final Transport transport = new Transport() {
        @Override
        public Response get(URI url, Map<String, String> headers) {
            return record("get");
        }

        @Override
        public Response post(URI url, Map<String, String> headers, String body) {
            return record("post");
        }

        @Override
        public Response postBinary(URI url, Map<String, String> headers, byte[] body) {
            return record("postBinary");
        }

        @Override
        public Response put(URI url, Map<String, String> headers, String body) {
            return record("put");
        }

        @Override
        public Response putBinary(URI url, Map<String, String> headers, byte[] body) {
            return record("putBinary");
        }

        @Override
        public Response patch(URI url, Map<String, String> headers, String body) {
            return record("patch");
        }

        @Override
        public Response delete(URI url, Map<String, String> headers) {
            return record("delete");
        }

        @Override
        public Response execute(Request request) {
            return record("execute");
        }

        @Override
        public CompletableFuture<Response> getAsync(URI url, Map<String, String> headers) {
            return CompletableFuture.completedFuture(record("getAsync"));
        }

        @Override
        public CompletableFuture<Response> executeAsync(Request request) {
            return CompletableFuture.completedFuture(record("executeAsync " + request.method()));
        }
    };

    private Response record(String name) {
        used.add(name);
        return new Response(200, Map.of(), "");
    }

    private static List<ApiCall<Integer>> calls() {
        byte[] bytes = { 1 };
        return List.of(ApiCall.get(URL, HEADERS, STATUS), ApiCall.post(URL, HEADERS, "body", STATUS),
                ApiCall.postBinary(URL, HEADERS, bytes, STATUS), ApiCall.put(URL, HEADERS, "body", STATUS),
                ApiCall.putBinary(URL, HEADERS, bytes, STATUS), ApiCall.of(Method.PATCH, URL, HEADERS, "body", STATUS),
                ApiCall.delete(URL, HEADERS, STATUS), ApiCall.of(Method.DELETE, URL, HEADERS, "body", STATUS));
    }

    @Test
    @DisplayName("A blocking call goes through the transport method of its HTTP method")
    void usesTheMethodOfTheTransport() {
        calls().forEach(call -> assertThat(call.execute(transport)).isEqualTo(200));

        assertThat(used).containsExactly("get", "post", "postBinary", "put", "putBinary", "patch", "delete", "execute");
    }

    @Test
    @DisplayName("An asynchronous call goes through the asynchronous method of its HTTP method")
    void usesTheAsynchronousMethodOfTheTransport() {
        calls().forEach(call -> assertThat(call.send(transport).join()).isEqualTo(200));

        assertThat(used).containsExactly("getAsync", "executeAsync POST", "executeAsync POST", "executeAsync PUT",
                "executeAsync PUT", "executeAsync PATCH", "executeAsync DELETE", "executeAsync DELETE");
    }
}
