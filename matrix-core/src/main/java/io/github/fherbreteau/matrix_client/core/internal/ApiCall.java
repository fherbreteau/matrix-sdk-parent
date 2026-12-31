package io.github.fherbreteau.matrix_client.core.internal;

import java.net.URI;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.function.Function;
import java.util.function.Supplier;

import io.github.fherbreteau.matrix_client.core.transport.Method;
import io.github.fherbreteau.matrix_client.core.transport.Request;
import io.github.fherbreteau.matrix_client.core.transport.Response;
import io.github.fherbreteau.matrix_client.core.transport.Transport;

/**
 * A request to the homeserver together with the way its response is read, shared by the blocking and the asynchronous
 * form of an operation.
 *
 * @param <T>     the result of the operation
 * @param request the request to send
 * @param reader  returns the result of a response, or throws
 */
record ApiCall<T>(Request request, Function<Response, T> reader) {

    static <T> ApiCall<T> of(Method method, URI url, Map<String, String> headers, String body,
            Function<Response, T> reader) {
        return new ApiCall<>(new Request(method, url, headers, body), reader);
    }

    static <T> ApiCall<T> get(URI url, Map<String, String> headers, Function<Response, T> reader) {
        return of(Method.GET, url, headers, null, reader);
    }

    static <T> ApiCall<T> post(URI url, Map<String, String> headers, String body, Function<Response, T> reader) {
        return of(Method.POST, url, headers, body, reader);
    }

    static <T> ApiCall<T> put(URI url, Map<String, String> headers, String body, Function<Response, T> reader) {
        return of(Method.PUT, url, headers, body, reader);
    }

    static <T> ApiCall<T> delete(URI url, Map<String, String> headers, Function<Response, T> reader) {
        return of(Method.DELETE, url, headers, null, reader);
    }

    static <T> ApiCall<T> postBinary(URI url, Map<String, String> headers, byte[] body, Function<Response, T> reader) {
        return new ApiCall<>(new Request(Method.POST, url, headers, null, body), reader);
    }

    static <T> ApiCall<T> putBinary(URI url, Map<String, String> headers, byte[] body, Function<Response, T> reader) {
        return new ApiCall<>(new Request(Method.PUT, url, headers, null, body), reader);
    }

    /** Returns the same call with another result. */
    <R> ApiCall<R> map(Function<? super T, ? extends R> mapper) {
        return new ApiCall<>(request, reader.andThen(mapper));
    }

    T execute(Transport transport) {
        return reader.apply(transport.execute(request));
    }

    /** Sends the request; cancelling the returned future cancels it. */
    CompletableFuture<T> send(Transport transport) {
        return Futures.apply(transport.executeAsync(request), reader);
    }

    /**
     * Prepares a call away from the caller, since preparing it may block (first login, server versions of a virtual
     * user), then sends it.
     */
    static <T> CompletableFuture<T> async(Transport transport, Supplier<ApiCall<T>> prepare) {
        return Futures.unwrap(Futures.compose(StreamedBodies.readAsync(prepare), call -> call.send(transport)));
    }
}
