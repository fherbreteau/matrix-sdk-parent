package io.github.fherbreteau.matrix_client.core.transport;

import java.net.URI;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

import io.github.fherbreteau.matrix_client.core.exception.MatrixException;

/**
 * Sends synchronous or asynchronous HTTP requests for Matrix client operations.
 *
 * <p>
 * This SDK SPI has no direct Matrix specification counterpart; individual requests correspond to endpoint definitions
 * in the Client-Server API.
 */
public interface Transport extends AutoCloseable {

    /**
     * Releases resources owned by this transport.
     *
     * <p>
     * Implementations without owned resources may keep the default no-op implementation.
     */
    @Override
    default void close() {
    }

    /**
     * Sends a GET request.
     *
     * @param url     request URI
     * @param headers request headers
     * @return the HTTP response
     * @throws MatrixException if the request cannot be completed
     */
    default Response get(URI url, Map<String, String> headers) {
        return execute(new Request(Method.GET, url, headers, null));
    }

    /**
     * Sends a POST request with a textual body.
     *
     * @param url     request URI
     * @param headers request headers
     * @param body    textual request body
     * @return the HTTP response
     * @throws MatrixException if the request cannot be completed
     */
    default Response post(URI url, Map<String, String> headers, String body) {
        return execute(new Request(Method.POST, url, headers, body));
    }

    /**
     * Sends a POST request with a binary body.
     *
     * @param url     request URI
     * @param headers request headers
     * @param body    binary request body
     * @return the HTTP response
     * @throws MatrixException if the request cannot be completed
     */
    default Response postBinary(URI url, Map<String, String> headers, byte[] body) {
        return execute(new Request(Method.POST, url, headers, null, body));
    }

    /**
     * Sends a PUT request with a textual body.
     *
     * @param url     request URI
     * @param headers request headers
     * @param body    textual request body
     * @return the HTTP response
     * @throws MatrixException if the request cannot be completed
     */
    default Response put(URI url, Map<String, String> headers, String body) {
        return execute(new Request(Method.PUT, url, headers, body));
    }

    /**
     * Sends a PUT request with a binary body.
     *
     * @param url     request URI
     * @param headers request headers
     * @param body    binary request body
     * @return the HTTP response
     * @throws MatrixException if the request cannot be completed
     */
    default Response putBinary(URI url, Map<String, String> headers, byte[] body) {
        return execute(new Request(Method.PUT, url, headers, null, body));
    }

    /**
     * Sends a PATCH request with a textual body.
     *
     * @param url     request URI
     * @param headers request headers
     * @param body    textual request body
     * @return the HTTP response
     * @throws MatrixException if the request cannot be completed
     */
    default Response patch(URI url, Map<String, String> headers, String body) {
        return execute(new Request(Method.PATCH, url, headers, body));
    }

    /**
     * Sends a DELETE request.
     *
     * @param url     request URI
     * @param headers request headers
     * @return the HTTP response
     * @throws MatrixException if the request cannot be completed
     */
    default Response delete(URI url, Map<String, String> headers) {
        return execute(new Request(Method.DELETE, url, headers, null));
    }

    /**
     * Executes a request synchronously.
     *
     * @param request request to send
     * @return the HTTP response
     * @throws MatrixException if the request cannot be completed
     */
    Response execute(Request request) throws MatrixException;

    /**
     * Sends a GET request asynchronously.
     *
     * @param url     request URI
     * @param headers request headers
     * @return a future completed with the HTTP response
     */
    default CompletableFuture<Response> getAsync(URI url, Map<String, String> headers) {
        return executeAsync(new Request(Method.GET, url, headers, null));
    }

    /**
     * Sends a POST request with a textual body asynchronously.
     *
     * @param url     request URI
     * @param headers request headers
     * @param body    textual request body
     * @return a future completed with the HTTP response
     */
    default CompletableFuture<Response> postAsync(URI url, Map<String, String> headers, String body) {
        return executeAsync(new Request(Method.POST, url, headers, body));
    }

    /**
     * Sends a POST request with a binary body asynchronously.
     *
     * @param url     request URI
     * @param headers request headers
     * @param body    binary request body
     * @return a future completed with the HTTP response
     */
    default CompletableFuture<Response> postBinaryAsync(URI url, Map<String, String> headers, byte[] body) {
        return executeAsync(new Request(Method.POST, url, headers, null, body));
    }

    /**
     * Sends a PUT request with a textual body asynchronously.
     *
     * @param url     request URI
     * @param headers request headers
     * @param body    textual request body
     * @return a future completed with the HTTP response
     */
    default CompletableFuture<Response> putAsync(URI url, Map<String, String> headers, String body) {
        return executeAsync(new Request(Method.PUT, url, headers, body));
    }

    /**
     * Sends a PUT request with a binary body asynchronously.
     *
     * @param url     request URI
     * @param headers request headers
     * @param body    binary request body
     * @return a future completed with the HTTP response
     */
    default CompletableFuture<Response> putBinaryAsync(URI url, Map<String, String> headers, byte[] body) {
        return executeAsync(new Request(Method.PUT, url, headers, null, body));
    }

    /**
     * Sends a PATCH request with a textual body asynchronously.
     *
     * @param url     request URI
     * @param headers request headers
     * @param body    textual request body
     * @return a future completed with the HTTP response
     */
    default CompletableFuture<Response> patchAsync(URI url, Map<String, String> headers, String body) {
        return executeAsync(new Request(Method.PATCH, url, headers, body));
    }

    /**
     * Sends a DELETE request asynchronously.
     *
     * @param url     request URI
     * @param headers request headers
     * @return a future completed with the HTTP response
     */
    default CompletableFuture<Response> deleteAsync(URI url, Map<String, String> headers) {
        return executeAsync(new Request(Method.DELETE, url, headers, null));
    }

    /**
     * Executes a request asynchronously.
     *
     * @param request request to send
     * @return a future completed with the HTTP response
     */
    CompletableFuture<Response> executeAsync(Request request);
}